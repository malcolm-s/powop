package org.powo.harvest.controller.admin;

import jakarta.servlet.http.HttpServletRequest;

import org.powo.harvest.service.HarvestRunService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/admin")
public class AdminHomeController {

	private final AdminControllerSupport support;

	public AdminHomeController(final HarvestRunService harvestRunService) {
		this.support = new AdminControllerSupport(harvestRunService);
	}

	@GetMapping
	public String index() {
		return "redirect:/admin/resources";
	}

	@GetMapping("/login")
	public String login(final HttpServletRequest request, final Model model) {
		model.addAttribute("page", support.page("Login", "login", request, model));
		var parameters = request.getParameterMap();
		model.addAttribute("loginError", parameters.containsKey("error"));
		model.addAttribute("loggedOut", parameters.containsKey("logout"));
		return "admin/login";
	}
}
