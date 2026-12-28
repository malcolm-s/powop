package org.powo.portal.service;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.powo.api.SearchableObjectService;
import org.powo.model.solr.DefaultQueryOption;
import org.powo.persistence.solr.QueryBuilder;
import org.powo.portal.view.BrowseLink;
import org.powo.portal.view.BrowsePage;
import org.powo.portal.view.BrowseRank;
import org.springframework.stereotype.Service;

@Service
public class BrowseService {

	public static final int PAGE_SIZE = 50;

	private final SearchableObjectService searchableObjectService;

	public BrowseService(SearchableObjectService searchableObjectService) {
		this.searchableObjectService = searchableObjectService;
	}

	public BrowsePage page(DefaultQueryOption defaultQuery, BrowseRank rank, int page) {
		var queryBuilder = new QueryBuilder(defaultQuery, Collections.emptyMap());
		queryBuilder.addParam("f", "accepted_names," + rank.filter())
				.addParam("sort", "scientific_name_asc")
				.addParam("page.size", String.valueOf(PAGE_SIZE))
				.addParam("page", String.valueOf(page - 1));
		var response = searchableObjectService.search(queryBuilder.build());
		var results = response == null ? null : response.getResults();
		if (results == null) {
			return new BrowsePage(List.of(), page, 0, 0);
		}
		var links = new ArrayList<BrowseLink>();
		for (var document : results) {
			var name = (String) document.getFieldValue("taxon.scientific_name_s_lower");
			if (name != null) {
				links.add(new BrowseLink(name, searchUrl(rank, name)));
			}
		}
		var total = results.getNumFound();
		var totalPages = (int) ((total + PAGE_SIZE - 1) / PAGE_SIZE);
		return new BrowsePage(links, page, totalPages, total);
	}

	private String searchUrl(BrowseRank rank, String name) {
		return "/results?q=" + URLEncoder.encode(rank.searchField() + ":" + name, StandardCharsets.UTF_8);
	}
}
