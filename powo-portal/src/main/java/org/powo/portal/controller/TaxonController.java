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

import java.util.Map;

import org.apache.commons.text.WordUtils;
import org.powo.common.IdUtil;
import org.powo.model.Taxon;
import org.powo.portal.service.IdentificationsViewService;
import org.powo.portal.service.PortalLayoutService;
import org.powo.portal.service.SiteTaxonService;
import org.powo.portal.service.TaxonImageService;
import org.powo.portal.view.Bibliography;
import org.powo.portal.view.Descriptions;
import org.powo.portal.view.Distributions;
import org.powo.portal.view.MeasurementOrFacts;
import org.powo.portal.view.ScientificNames;
import org.powo.portal.view.Sources;
import org.powo.portal.view.Summary;
import org.powo.portal.view.VernacularNames;
import org.powo.portal.view.TaxonImageSet;
import org.powo.portal.view.helpers.NameHelper;
import org.powo.site.Site;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
@RequestMapping("/taxon")
public class TaxonController extends LayoutController {

	private final SiteTaxonService service;
	private final TaxonImageService taxonImageService;
	private final IdentificationsViewService identificationsViewService;
	private final PortalLayoutService layout;
	private final NameHelper nameHelper;
	private final MessageSource messageSource;
	private final Map<String, String> siteRedirectKeys;

	public TaxonController(
			@Qualifier("currentSite") Site site,
			SiteTaxonService service,
			TaxonImageService taxonImageService,
			IdentificationsViewService identificationsViewService,
			PortalLayoutService layout,
			NameHelper nameHelper,
			MessageSource messageSource,
			@Value("#{${site.redirectkeys}}") Map<String, String> siteRedirectKeys) {
		super(site);
		this.service = service;
		this.taxonImageService = taxonImageService;
		this.identificationsViewService = identificationsViewService;
		this.layout = layout;
		this.nameHelper = nameHelper;
		this.messageSource = messageSource;
		this.siteRedirectKeys = siteRedirectKeys;
	}

	@GetMapping(path = { "/{identifier}" })
	public String show(@PathVariable String identifier,
			@RequestParam(required = false, value = "site") String siteRedirectKey,
			@RequestParam(required = false, value = "bibliographySort") String bibliographySort,
			Model model) {
		if (siteRedirectKey != null) {
			var target = siteRedirectKeys.get(siteRedirectKey);
			if (target != null) {
				// Clear the model, as otherwise the attributes are added to the HTTP query parameters
				model.asMap().clear();
				return "redirect:" + target + "/taxon/" + identifier;
			}
		}
		var taxon = service.load(IdUtil.fqName(identifier));
		var title = messageSource.getMessage(
				"site.taxon.title",
				new Object[] { taxon.getScientificName(), taxon.getScientificNameAuthorship() },
				site.defaultLocale());
		var summary = new Summary(taxon, messageSource).build();
		var imageSet = taxonImageService.getTaxonImageSet(taxon);
		var visibleImageSet = imageSet.getImages().isEmpty() ? null : imageSet;

		addDescriptionAttributes(model, taxon, summary, bibliographySort);
		addOtherAttributes(model, taxon, visibleImageSet);
		model.addAttribute("title", title);
		model.addAttribute("layout", layout.taxonPage(title, bodyClass(taxon), taxon, summary, visibleImageSet));
		model.addAttribute("names", nameHelper);
		model.addAttribute("messages", messageSource);
		model.addAttribute("locale", site.defaultLocale());
		return "portal/taxon";
	}

	private void addDescriptionAttributes(Model model, Taxon taxon, String summary, String bibliographySort) {
		model.addAttribute("taxon", taxon);
		model.addAttribute("summary", summary);
		model.addAttribute("sources", new Sources(taxon));

		var bibliography = new Bibliography(taxon, bibliographySort);
		var descriptions = new Descriptions(taxon, site.primarySource());
		var uses = new Descriptions(taxon, site.primarySource(), true);

		model.addAttribute("descriptions", descriptions.getBySource().isEmpty() ? null : descriptions);
		model.addAttribute("bibliography", bibliography.isEmpty() ? null : bibliography);
		model.addAttribute("uses", uses.getBySource().isEmpty() ? null : uses);
	}

	private void addOtherAttributes(Model model, Taxon taxon, TaxonImageSet imageSet) {
		var identifications = identificationsViewService.getIdentifications(taxon);
		var vernacularNames = new VernacularNames(taxon);

		var synonymNameUsages = service.getSynonymNameUsages(taxon);
		var children = service.getChildNameUsages(taxon);
		var distributions = taxon.getDistribution().isEmpty() ? null : new Distributions(taxon);
		var measurements = taxon.getMeasurementsOrFacts().isEmpty() ? null : new MeasurementOrFacts(taxon);

		model.addAttribute("synonyms", synonymNameUsages.isEmpty() ? null : new ScientificNames(synonymNameUsages));
		model.addAttribute("children", children.isEmpty() ? null : new ScientificNames(children));
		model.addAttribute("measurementOrFacts", measurements);
		model.addAttribute("distributions", distributions);
		model.addAttribute("vernacularNames", vernacularNames.getNames().isEmpty() ? null : vernacularNames);
		model.addAttribute("identifications", identifications.isEmpty() ? null : identifications);
		model.addAttribute("identificationsCount", identifications.size());
		model.addAttribute("imageSet", imageSet);
	}

	private String bodyClass(Taxon taxon) {
		if (taxon.looksAccepted()) {
			if (taxon.getTaxonRank() == null || taxon.getTaxonRank().isInfraspecific()) {
				return "s-theme-Infraspecific";
			} else {
				return String.format("s-theme-%s", WordUtils.capitalizeFully(taxon.getTaxonRank().toString()));
			}
		} else {
			return "s-theme-Synonym";
		}
	}
}
