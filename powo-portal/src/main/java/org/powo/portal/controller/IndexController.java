/*
 * This is eMonocot, a global online biodiversity information resource.
 *
 * Copyright © 2011–2015 The Board of Trustees of the Royal Botanic Gardens, Kew and The University of Oxford
 *
 * eMonocot is free software: you can redistribute it and/or modify it under the terms of the
 * GNU Affero General Public License as published by the Free Software Foundation, either version 3
 * of the License, or (at your option) any later version.
 *
 * eMonocot is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even
 * the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Affero General Public License for more details.
 *
 * The complete text of the GNU Affero General Public License is in the source repository as the file
 * ‘COPYING’.  It is also available from <http://www.gnu.org/licenses/>.
 */
package org.powo.portal.controller;

import org.powo.portal.service.PortalLayoutService;
import org.powo.portal.view.helpers.ImageHelper;
import org.powo.site.Site;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
@RequestMapping("/")
public class IndexController extends LayoutController {

	private final MessageSource messages;
	private final PortalLayoutService layout;
	private final ImageHelper images;

	public IndexController(
			@Qualifier("currentSite") Site site,
			MessageSource messages,
			PortalLayoutService layout,
			ImageHelper images) {
		super(site);
		this.messages = messages;
		this.layout = layout;
		this.images = images;
	}

	@RequestMapping(method = RequestMethod.GET)
	public String index(
		Model model,
		@RequestParam(name = "q", required = false) String query,
		@RequestParam(name = "f", required = false) String filterQuery
	) {
		if (query != null || filterQuery != null) {
			model.asMap().clear();
			model.addAttribute("q", query);
			model.addAttribute("f", filterQuery);
			return "redirect:/results";
		}

		var title = messages.getMessage("site.home.title", null, site.defaultLocale());
		model.addAttribute("title", title);
		model.addAttribute("layout", layout.indexPage(title));
		model.addAttribute("featuredTaxaSections", site.featuredTaxaSections());
		model.addAttribute("counts", site.getFormattedTaxonCounts());
		model.addAttribute("images", images);
		model.addAttribute("messages", messages);
		model.addAttribute("locale", site.defaultLocale());
		return "portal/index";
	}
}
