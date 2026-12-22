package org.powo.harvest.controller.admin;

import jakarta.servlet.http.HttpServletRequest;

import org.powo.harvest.service.HarvestRunService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
@RequestMapping("/admin")
public class AdminHomeController extends AdminControllerSupport {

	public AdminHomeController(final HarvestRunService harvestRunService) {
		super(harvestRunService);
	}

	@GetMapping
	public String index() {
		return "redirect:/admin/resources";
	}

	@GetMapping("/login")
	public String login(
			@RequestParam(name = "error", required = false) final String error,
			@RequestParam(name = "logout", required = false) final String logout,
			final HttpServletRequest request,
			final Model model) {
		model.addAttribute("page", page("Login", "login", request, model));
		model.addAttribute("loginError", error != null);
		model.addAttribute("loggedOut", logout != null);
		return "admin/login";
	}
}
