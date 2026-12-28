package org.powo.portal.controller;

import java.util.stream.IntStream;

import org.powo.portal.service.BrowseService;
import org.powo.portal.service.PortalLayoutService;
import org.powo.portal.view.BrowseRank;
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
	private final BrowseService browse;
	private final PortalLayoutService layout;
	private final MessageSource messages;

	public BrowseController(
			@Qualifier("currentSite") Site site,
			BrowseService browse,
			PortalLayoutService layout,
			MessageSource messages) {
		this.site = site;
		this.browse = browse;
		this.layout = layout;
		this.messages = messages;
	}

	@GetMapping
	public String browseFamilies(@RequestParam(name = "page", defaultValue = "1") int page, Model model) {
		return render(BrowseRank.FAMILY, page, model);
	}

	@GetMapping("/genus")
	public String browseGenera(@RequestParam(name = "page", defaultValue = "1") int page, Model model) {
		return render(BrowseRank.GENUS, page, model);
	}

	private String render(BrowseRank rank, int page, Model model) {
		var browsePage = browse.page(site.defaultQuery(), rank, Math.max(page, 1));
		if (browsePage.totalPages() > 0 && browsePage.page() > browsePage.totalPages()) {
			return "redirect:" + rank.path() + "?page=" + browsePage.totalPages();
		}
		model.addAttribute("layout", layout.page(messages.getMessage(
				rank.titleKey(), null, site.defaultLocale())));
		model.addAttribute("rank", rank);
		model.addAttribute("links", browsePage.links());
		model.addAttribute("pageNumbers", IntStream.rangeClosed(1, browsePage.totalPages()).boxed().toList());
		model.addAttribute("currentPage", browsePage.page());
		model.addAttribute("totalPages", browsePage.totalPages());
		model.addAttribute("total", browsePage.total());
		return "portal/browse";
	}
}
