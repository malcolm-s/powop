package org.powo.portal.controller;

import jakarta.servlet.http.HttpServletResponse;

import org.powo.portal.service.PortalLayoutService;
import org.powo.site.Site;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;

@Controller
public class ExceptionHandlerController extends LayoutController {

	private final MessageSource messages;
	private final PortalLayoutService layout;

	public ExceptionHandlerController(
			@Qualifier("currentSite") Site site,
			MessageSource messages,
			PortalLayoutService layout) {
		super(site);
		this.messages = messages;
		this.layout = layout;
	}

	@RequestMapping(value = "/not-found-error", method = RequestMethod.GET)
	public String notFoundError(HttpServletResponse response, Model model) {
		response.setStatus(404);
		return render(model, "Page not found");
	}

	@RequestMapping(value = "/generic-error", method = RequestMethod.GET)
	public String error(HttpServletResponse response, Model model) {
		response.setStatus(500);
		return render(model, "Something has gone wrong");
	}

	private String render(Model model, String text) {
		var title = messages.getMessage("site.home.title", null, site.defaultLocale());
		model.addAttribute("layout", layout.errorPage(title));
		model.addAttribute("message", text);
		return "portal/error";
	}
}
