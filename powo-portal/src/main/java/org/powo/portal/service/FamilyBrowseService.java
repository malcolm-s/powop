package org.powo.portal.service;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.powo.api.SearchableObjectService;
import org.powo.model.solr.DefaultQueryOption;
import org.powo.persistence.solr.QueryBuilder;
import org.powo.portal.view.FamilyLink;
import org.powo.portal.view.FamilyPage;
import org.springframework.stereotype.Service;

@Service
public class FamilyBrowseService {

	public static final int PAGE_SIZE = 50;

	private final SearchableObjectService searchableObjectService;

	public FamilyBrowseService(SearchableObjectService searchableObjectService) {
		this.searchableObjectService = searchableObjectService;
	}

	public FamilyPage page(DefaultQueryOption defaultQuery, int page) {
		var queryBuilder = new QueryBuilder(defaultQuery, Collections.emptyMap());
		queryBuilder.addParam("f", "accepted_names,family_f")
				.addParam("sort", "name_asc")
				.addParam("page.size", String.valueOf(PAGE_SIZE))
				.addParam("page", String.valueOf(page - 1));
		var response = searchableObjectService.search(queryBuilder.build());
		var results = response == null ? null : response.getResults();
		if (results == null) {
			return new FamilyPage(List.of(), page, 0, 0);
		}
		var families = new ArrayList<FamilyLink>();
		for (var document : results) {
			var name = (String) document.getFieldValue("taxon.scientific_name_s_lower");
			if (name != null) {
				families.add(new FamilyLink(name, searchUrl(name)));
			}
		}
		var totalFamilies = results.getNumFound();
		var totalPages = (int) ((totalFamilies + PAGE_SIZE - 1) / PAGE_SIZE);
		return new FamilyPage(families, page, totalPages, totalFamilies);
	}

	private String searchUrl(String name) {
		return "/results?q=" + URLEncoder.encode("family:" + name, StandardCharsets.UTF_8);
	}
}
