package org.powo.harvest.controller.admin;

import java.io.IOException;
import java.security.Principal;

import jakarta.servlet.http.HttpServletRequest;

import org.powo.harvest.service.ConfigurationService;
import org.powo.harvest.service.HarvestRunService;
import org.powo.model.ConfigurationExport;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import tools.jackson.databind.ObjectMapper;

@Controller
@RequestMapping("/admin/config")
public class AdminConfigController {

	private final AdminControllerSupport support;

	private final ConfigurationService configurationService;

	private final ObjectMapper objectMapper;

	public AdminConfigController(
			final HarvestRunService harvestRunService,
			final ConfigurationService configurationService,
			final ObjectMapper objectMapper) {
		this.support = new AdminControllerSupport(harvestRunService);
		this.configurationService = configurationService;
		this.objectMapper = objectMapper;
	}

	@GetMapping
	public String index(
			final Principal principal,
			final HttpServletRequest request,
			final Model model) {
		model.addAttribute("page", support.page("Configuration", "config", request, model));
		model.addAttribute("username", principal == null ? "" : principal.getName());
		return "admin/config/index";
	}

	@PostMapping("/import")
	public String importConfiguration(
			@RequestParam("file") final MultipartFile file,
			final RedirectAttributes redirect) {
		if (file == null || file.isEmpty()) {
			redirect.addFlashAttribute("error", "Choose a configuration file");
			return "redirect:/admin/config";
		}
		try (var stream = file.getInputStream()) {
			var conf = objectMapper.readValue(stream, ConfigurationExport.class);
			configurationService.importConfiguration(conf);
			redirect.addFlashAttribute("message", "Loaded configuration");
		} catch (DataIntegrityViolationException e) {
			redirect.addFlashAttribute("error",
					"Configuration already loaded into database. This is designed to load an empty database");
		} catch (IOException | RuntimeException e) {
			redirect.addFlashAttribute("error", "Could not load configuration: " + e.getMessage());
		}
		return "redirect:/admin/config";
	}
}
