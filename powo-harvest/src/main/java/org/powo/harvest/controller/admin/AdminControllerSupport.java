package org.powo.harvest.controller.admin;

import java.util.List;
import java.util.stream.Collectors;

import jakarta.servlet.http.HttpServletRequest;

import org.powo.harvest.service.HarvestRunService;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;

/**
 * Shared helpers for the server-rendered admin pages.
 */
public final class AdminControllerSupport {

	private static final String DEFAULT_CSRF_PARAMETER = "_csrf";

	private final HarvestRunService harvestRunService;

	public AdminControllerSupport(final HarvestRunService harvestRunService) {
		this.harvestRunService = harvestRunService;
	}

	public AdminPage page(
			final String title,
			final String active,
			final HttpServletRequest request,
			final Model model) {
		var csrf = csrfToken(request);
		return new AdminPage(
				title,
				active,
				request.getContextPath(),
				harvestRunService.isRunning(),
				csrf == null ? DEFAULT_CSRF_PARAMETER : csrf.getParameterName(),
				csrf == null ? "" : csrf.getToken(),
				message(model, "message"),
				message(model, "error"));
	}

	public void startResourceRun(final String identifier) {
		harvestRunService.runResource(identifier);
	}

	public void startRunAll() {
		harvestRunService.runAll();
	}

	public void startRunReindex() {
		harvestRunService.runReindex();
	}

	public static List<String> errors(final BindingResult result) {
		return result.getAllErrors().stream()
				.map(error -> error instanceof FieldError field
						? field.getField() + " " + field.getDefaultMessage()
						: error.getDefaultMessage())
				.collect(Collectors.toList());
	}

	public static String slugify(final String title) {
		if (title == null) {
			return "";
		}
		return title.trim()
				.replaceAll("\\W+", "-")
				.replaceAll("^-+", "")
				.replaceAll("-+$", "");
	}

	private static CsrfToken csrfToken(final HttpServletRequest request) {
		var attribute = request.getAttribute(CsrfToken.class.getName());
		if (attribute instanceof CsrfToken token) {
			return token;
		}
		return null;
	}

	private static String message(final Model model, final String name) {
		var value = model.getAttribute(name);
		return value == null ? "" : value.toString();
	}
}
