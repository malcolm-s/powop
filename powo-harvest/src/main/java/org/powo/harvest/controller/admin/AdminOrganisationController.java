package org.powo.harvest.controller.admin;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

import org.powo.api.OrganisationService;
import org.powo.harvest.service.HarvestRunService;
import org.powo.harvest.service.JobExecutionService;
import org.powo.model.registry.Organisation;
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
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/organisations")
public class AdminOrganisationController extends AdminControllerSupport {

	private static final int RUN_HISTORY_LIMIT = 200;

	private final OrganisationService organisationService;

	private final JobExecutionService jobExecutionService;

	public AdminOrganisationController(
			final HarvestRunService harvestRunService,
			final OrganisationService organisationService,
			final JobExecutionService jobExecutionService) {
		super(harvestRunService);
		this.organisationService = organisationService;
		this.jobExecutionService = jobExecutionService;
	}

	@GetMapping
	public String list(final HttpServletRequest request, final Model model) {
		var organisations = organisationService.list().stream()
				.sorted(Comparator.comparing(Organisation::getTitle,
						Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER)))
				.toList();
		model.addAttribute("page", page("Organisations", "organisations", request, model));
		model.addAttribute("organisations", organisations);
		return "admin/organisations/list";
	}

	@GetMapping("/new")
	public String createForm(final HttpServletRequest request, final Model model) {
		return formView(model, new OrganisationForm(), null, List.of(), request, "New organisation", false);
	}

	@PostMapping
	public String create(
			@Valid @ModelAttribute("form") final OrganisationForm form,
			final BindingResult result,
			final HttpServletRequest request,
			final Model model,
			final RedirectAttributes redirect) {
		if (result.hasErrors()) {
			return formView(model, form, result, List.of(), request, "New organisation", false);
		}
		var identifier = slugify(form.getTitle());
		if (identifier.isEmpty()) {
			result.rejectValue("title", "identifier", "must contain letters or numbers");
			return formView(model, form, result, List.of(), request, "New organisation", false);
		}
		if (organisationService.find(identifier) != null) {
			result.rejectValue("title", "identifier", "already used by another organisation");
			return formView(model, form, result, List.of(), request, "New organisation", false);
		}
		var organisation = Organisation.builder()
				.title(form.getTitle())
				.abbreviation(form.getAbbreviation())
				.description(form.getDescription())
				.bibliographicCitation(form.getBibliographicCitation())
				.subject(form.getSubject())
				.build();
		organisation.setIdentifier(identifier);
		try {
			organisationService.save(organisation);
		} catch (DataIntegrityViolationException e) {
			result.reject("save", "Could not save organisation: identifier already used");
			return formView(model, form, result, List.of(), request, "New organisation", false);
		}
		redirect.addFlashAttribute("message", "Created " + organisation.getTitle());
		return "redirect:/admin/organisations";
	}

	@GetMapping("/{identifier}")
	public String editForm(
			@PathVariable final String identifier,
			final HttpServletRequest request,
			final Model model,
			final RedirectAttributes redirect) {
		var organisation = organisationService.find(identifier);
		if (organisation == null) {
			redirect.addFlashAttribute("error", "Organisation not found: " + identifier);
			return "redirect:/admin/organisations";
		}
		var resources = resourceRows(organisation);
		return formView(model, OrganisationForm.from(organisation), null, resources, request,
				"Organisation: " + organisation.getTitle(), true);
	}

	@PostMapping("/{identifier}")
	public String update(
			@PathVariable final String identifier,
			@Valid @ModelAttribute("form") final OrganisationForm form,
			final BindingResult result,
			final HttpServletRequest request,
			final Model model,
			final RedirectAttributes redirect) {
		var existing = organisationService.find(identifier);
		if (existing == null) {
			redirect.addFlashAttribute("error", "Organisation not found: " + identifier);
			return "redirect:/admin/organisations";
		}
		form.setIdentifier(identifier);
		if (result.hasErrors()) {
			return formView(model, form, result, resourceRows(existing), request,
					"Organisation: " + existing.getTitle(), true);
		}
		existing.setTitle(form.getTitle());
		existing.setAbbreviation(form.getAbbreviation());
		existing.setDescription(form.getDescription());
		existing.setBibliographicCitation(form.getBibliographicCitation());
		existing.setSubject(form.getSubject());
		organisationService.save(existing);
		redirect.addFlashAttribute("message", "Updated " + existing.getTitle());
		return "redirect:/admin/organisations/" + identifier;
	}

	@GetMapping("/{identifier}/delete")
	public String confirmDelete(
			@PathVariable final String identifier,
			final HttpServletRequest request,
			final Model model,
			final RedirectAttributes redirect) {
		var organisation = organisationService.find(identifier);
		if (organisation == null) {
			redirect.addFlashAttribute("error", "Organisation not found: " + identifier);
			return "redirect:/admin/organisations";
		}
		model.addAttribute("page", page("Delete organisation", "organisations", request, model));
		model.addAttribute("heading", "Delete " + organisation.getTitle() + "?");
		model.addAttribute("text", "This is irreversible and will delete all associated resources and data.");
		model.addAttribute("action", request.getContextPath()
				+ "/admin/organisations/" + organisation.getIdentifier() + "/delete");
		model.addAttribute("cancelUrl", request.getContextPath()
				+ "/admin/organisations/" + organisation.getIdentifier());
		return "admin/confirm";
	}

	@PostMapping("/{identifier}/delete")
	public String delete(
			@PathVariable final String identifier,
			final RedirectAttributes redirect) {
		var organisation = organisationService.find(identifier);
		if (organisation == null) {
			redirect.addFlashAttribute("error", "Organisation not found: " + identifier);
			return "redirect:/admin/organisations";
		}
		organisationService.delete(identifier);
		redirect.addFlashAttribute("message", "Deleted " + organisation.getTitle());
		return "redirect:/admin/organisations";
	}

	private List<ResourceRow> resourceRows(final Organisation organisation) {
		var runs = jobExecutionService.latestRunsByResource(RUN_HISTORY_LIMIT);
		var resources = organisation.getResources() == null
				? List.<Resource>of()
				: organisation.getResources().stream().sorted(HarvestRunService.RUN_ORDER).toList();
		var rows = new ArrayList<ResourceRow>();
		int order = 1;
		for (var resource : resources) {
			rows.add(new ResourceRow(resource, order++, runs.get(resource.getIdentifier())));
		}
		return rows;
	}

	private String formView(
			final Model model,
			final OrganisationForm form,
			final BindingResult result,
			final List<ResourceRow> resources,
			final HttpServletRequest request,
			final String title,
			final boolean editing) {
		model.addAttribute("page", page(title, "organisations", request, model));
		model.addAttribute("form", form);
		model.addAttribute("resources", resources);
		model.addAttribute("errors", result == null ? List.of() : errors(result));
		model.addAttribute("editing", editing);
		return "admin/organisations/form";
	}
}
