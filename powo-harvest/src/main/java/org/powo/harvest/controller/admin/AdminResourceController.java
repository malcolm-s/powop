package org.powo.harvest.controller.admin;

import java.util.ArrayList;
import java.util.List;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

import org.powo.api.OrganisationService;
import org.powo.api.ResourceService;
import org.powo.harvest.service.HarvestRunService;
import org.powo.harvest.service.JobExecutionService;
import org.powo.model.constants.TaxonMode;
import org.powo.model.registry.Resource;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/resources")
public class AdminResourceController extends AdminControllerSupport {

	private static final int RUN_HISTORY_LIMIT = 200;

	private final ResourceService resourceService;

	private final OrganisationService organisationService;

	private final JobExecutionService jobExecutionService;

	private final HarvestRunService harvestRunService;

	public AdminResourceController(
			final HarvestRunService harvestRunService,
			final ResourceService resourceService,
			final OrganisationService organisationService,
			final JobExecutionService jobExecutionService) {
		super(harvestRunService);
		this.harvestRunService = harvestRunService;
		this.resourceService = resourceService;
		this.organisationService = organisationService;
		this.jobExecutionService = jobExecutionService;
	}

	@GetMapping
	public String list(final HttpServletRequest request, final Model model) {
		var runs = jobExecutionService.latestRunsByResource(RUN_HISTORY_LIMIT);
		var resources = resourceService.list().stream()
				.sorted(HarvestRunService.RUN_ORDER)
				.toList();
		var rows = new ArrayList<ResourceRow>();
		int order = 1;
		for (var resource : resources) {
			rows.add(new ResourceRow(resource, order++, runs.get(resource.getIdentifier())));
		}
		model.addAttribute("page", page("Resources", "resources", request, model));
		model.addAttribute("resources", rows);
		return "admin/resources/list";
	}

	@GetMapping("/new")
	public String createForm(
			@RequestParam(name = "organisation", required = false) final String organisation,
			final HttpServletRequest request,
			final Model model) {
		var form = new ResourceForm();
		form.setOrganisation(organisation);
		return formView(model, form, null, request, "New resource", false);
	}

	@PostMapping
	public String create(
			@Valid @ModelAttribute("form") final ResourceForm form,
			final BindingResult result,
			final HttpServletRequest request,
			final Model model,
			final RedirectAttributes redirect) {
		if (result.hasErrors()) {
			return formView(model, form, result, request, "New resource", false);
		}
		var organisation = organisationService.find(form.getOrganisation());
		if (organisation == null) {
			result.reject("organisation", "Organisation not found");
			return formView(model, form, result, request, "New resource", false);
		}
		var identifier = slugify(form.getTitle());
		if (identifier.isEmpty()) {
			result.rejectValue("title", "identifier", "must contain letters or numbers");
			return formView(model, form, result, request, "New resource", false);
		}
		if (resourceService.find(identifier) != null) {
			result.rejectValue("title", "identifier", "already used by another resource");
			return formView(model, form, result, request, "New resource", false);
		}
		var resource = Resource.builder()
				.title(form.getTitle())
				.uri(form.getUri())
				.organisation(organisation)
				.taxonMode(form.getTaxonMode() == null ? TaxonMode.NONE : form.getTaxonMode())
				.imagePrefix(form.getImagePrefix())
				.skippedContentTypes(form.copySkippedContentTypes())
				.build();
		resource.setIdentifier(identifier);
		try {
			resourceService.save(resource);
		} catch (DataIntegrityViolationException e) {
			result.reject("save", "Could not save resource: identifier already used");
			return formView(model, form, result, request, "New resource", false);
		}
		redirect.addFlashAttribute("message", "Created " + resource.getTitle());
		return "redirect:/admin/resources";
	}

	@GetMapping("/{identifier}")
	public String editForm(
			@PathVariable final String identifier,
			final HttpServletRequest request,
			final Model model,
			final RedirectAttributes redirect) {
		var resource = resourceService.find(identifier);
		if (resource == null) {
			redirect.addFlashAttribute("error", "Resource not found: " + identifier);
			return "redirect:/admin/resources";
		}
		return formView(model, ResourceForm.from(resource), null, request,
				"Edit resource: " + resource.getTitle(), true);
	}

	@PostMapping("/{identifier}")
	public String update(
			@PathVariable final String identifier,
			@Valid @ModelAttribute("form") final ResourceForm form,
			final BindingResult result,
			final HttpServletRequest request,
			final Model model,
			final RedirectAttributes redirect) {
		var existing = resourceService.find(identifier);
		if (existing == null) {
			redirect.addFlashAttribute("error", "Resource not found: " + identifier);
			return "redirect:/admin/resources";
		}
		form.setIdentifier(identifier);
		if (result.hasErrors()) {
			return formView(model, form, result, request, "Edit resource: " + existing.getTitle(), true);
		}
		var organisation = organisationService.find(form.getOrganisation());
		if (organisation == null) {
			result.reject("organisation", "Organisation not found");
			return formView(model, form, result, request, "Edit resource: " + existing.getTitle(), true);
		}
		existing.setTitle(form.getTitle());
		existing.setUri(form.getUri());
		existing.setOrganisation(organisation);
		existing.setTaxonMode(form.getTaxonMode() == null ? TaxonMode.NONE : form.getTaxonMode());
		existing.setImagePrefix(form.getImagePrefix());
		existing.setSkippedContentTypes(form.copySkippedContentTypes());
		resourceService.save(existing);
		redirect.addFlashAttribute("message", "Updated " + existing.getTitle());
		return "redirect:/admin/resources/" + identifier;
	}

	@GetMapping("/{identifier}/delete")
	public String confirmDelete(
			@PathVariable final String identifier,
			final HttpServletRequest request,
			final Model model,
			final RedirectAttributes redirect) {
		var resource = resourceService.find(identifier);
		if (resource == null) {
			redirect.addFlashAttribute("error", "Resource not found: " + identifier);
			return "redirect:/admin/resources";
		}
		model.addAttribute("page", page("Delete resource", "resources", request, model));
		model.addAttribute("heading", "Delete " + resource.getTitle() + "?");
		model.addAttribute("text", "This is irreversible and will delete all associated data.");
		model.addAttribute("action", request.getContextPath()
				+ "/admin/resources/" + resource.getIdentifier() + "/delete");
		model.addAttribute("cancelUrl", request.getContextPath() + "/admin/resources");
		return "admin/confirm";
	}

	@PostMapping("/{identifier}/delete")
	public String delete(
			@PathVariable final String identifier,
			final RedirectAttributes redirect) {
		var resource = resourceService.find(identifier);
		if (resource == null) {
			redirect.addFlashAttribute("error", "Resource not found: " + identifier);
			return "redirect:/admin/resources";
		}
		resourceService.delete(identifier);
		redirect.addFlashAttribute("message", "Deleted " + resource.getTitle());
		return "redirect:/admin/resources";
	}

	@PostMapping("/{identifier}/run")
	public String run(
			@PathVariable final String identifier,
			final RedirectAttributes redirect) {
		var resource = resourceService.find(identifier);
		if (resource == null) {
			redirect.addFlashAttribute("error", "Resource not found: " + identifier);
			return "redirect:/admin/resources";
		}
		try {
			harvestRunService.runResource(identifier);
			redirect.addFlashAttribute("message", "Started harvesting " + resource.getTitle());
		} catch (IllegalStateException e) {
			redirect.addFlashAttribute("error", "A harvest is already running");
		}
		return "redirect:/admin/resources";
	}

	private String formView(
			final Model model,
			final ResourceForm form,
			final BindingResult result,
			final HttpServletRequest request,
			final String title,
			final boolean editing) {
		model.addAttribute("page", page(title, "resources", request, model));
		model.addAttribute("form", form);
		model.addAttribute("organisations", organisationService.list());
		model.addAttribute("errors", result == null ? List.of() : errors(result));
		model.addAttribute("editing", editing);
		return "admin/resources/form";
	}
}
