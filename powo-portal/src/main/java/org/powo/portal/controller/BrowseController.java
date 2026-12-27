package org.powo.portal.controller;

import java.util.stream.IntStream;

import org.powo.portal.service.FamilyBrowseService;
import org.powo.portal.service.PortalLayoutService;
import org.powo.site.Site;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
@RequestMapping("/browse")
public class BrowseController {

	private final Site site;
	private final FamilyBrowseService families;
	private final PortalLayoutService layout;
	private final MessageSource messages;

	public BrowseController(
			@Qualifier("currentSite") Site site,
			FamilyBrowseService families,
			PortalLayoutService layout,
			MessageSource messages) {
		this.site = site;
		this.families = families;
		this.layout = layout;
		this.messages = messages;
	}

	@GetMapping
	public String browse(@RequestParam(name = "page", defaultValue = "1") int page, Model model) {
		var familyPage = families.page(site.defaultQuery(), Math.max(page, 1));
		if (familyPage.totalPages() > 0 && familyPage.page() > familyPage.totalPages()) {
			return "redirect:/browse?page=" + familyPage.totalPages();
		}
		model.addAttribute("layout", layout.page(messages.getMessage(
				"site.browse.title", null, site.defaultLocale())));
		model.addAttribute("families", familyPage.families());
		model.addAttribute("pageNumbers", IntStream.rangeClosed(1, familyPage.totalPages()).boxed().toList());
		model.addAttribute("currentPage", familyPage.page());
		model.addAttribute("totalPages", familyPage.totalPages());
		model.addAttribute("totalFamilies", familyPage.totalFamilies());
		return "portal/browse";
	}
}
