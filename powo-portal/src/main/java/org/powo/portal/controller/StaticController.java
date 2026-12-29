package org.powo.portal.controller;

import java.text.SimpleDateFormat;
import java.util.Date;

import org.powo.portal.service.PortalLayoutService;
import org.powo.site.Site;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;

@Controller
public class StaticController extends LayoutController {

	private final MessageSource messages;
	private final PortalLayoutService layout;

	public StaticController(
			@Qualifier("currentSite") Site site,
			MessageSource messages,
			PortalLayoutService layout) {
		super(site);
		this.messages = messages;
		this.layout = layout;
	}

	@RequestMapping(value = "/what-we-do", method = RequestMethod.GET)
	public String whatWeDo(Model model) {
		return render(model, "What we do", "portal/pages/what_we_do");
	}

	@RequestMapping(value = "/cite-us", method = RequestMethod.GET)
	public String citeUs(Model model) {
		var yearFormat = new SimpleDateFormat("yyyy");
		var dateFormat = new SimpleDateFormat("dd MMMMM yyyy");
		var date = new Date();
		model.addAttribute("citationYear", yearFormat.format(date));
		model.addAttribute("citationDate", dateFormat.format(date));
		return render(model, "Cite us", "portal/pages/cite_us");
	}

	@RequestMapping(value = "/about", method = RequestMethod.GET)
	public String about(Model model) {
		return render(model, "About", "portal/pages/about");
	}

	@RequestMapping(value = "/search-help", method = RequestMethod.GET)
	public String searchHelp(Model model) {
		return render(model, "Help", "portal/pages/search_help");
	}

	@RequestMapping(value = "/contact", method = RequestMethod.GET)
	public String contact(Model model) {
		return render(model, "Contact", "portal/pages/contact");
	}

	private String render(Model model, String name, String view) {
		var title = messages.getMessage("site.static.title", new Object[] { name }, site.defaultLocale());
		model.addAttribute("title", title);
		model.addAttribute("layout", layout.page(title));
		model.addAttribute("messages", messages);
		model.addAttribute("locale", site.defaultLocale());
		return view;
	}
}
