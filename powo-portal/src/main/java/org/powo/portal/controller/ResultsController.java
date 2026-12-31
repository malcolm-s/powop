package org.powo.portal.controller;

import java.io.IOException;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import org.apache.solr.client.solrj.SolrQuery;
import org.apache.solr.client.solrj.SolrServerException;
import org.powo.api.SearchableObjectService;
import org.powo.model.solr.SolrFieldNameMappings;
import org.powo.persistence.solr.QueryBuilder;
import org.powo.portal.json.ResponseBuilder;
import org.powo.portal.json.SearchResponse;
import org.powo.portal.search.SearchField;
import org.powo.portal.search.SearchForm;
import org.powo.portal.search.SearchQueryBuilder;
import org.powo.portal.service.PortalLayoutService;
import org.powo.portal.view.ResultsPage;
import org.powo.portal.view.helpers.NameHelper;
import org.powo.site.Site;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
@RequestMapping("/results")
public class ResultsController extends LayoutController {

	/** Parameters used by both the search form and the result controls. */
	private static final Set<String> COMMON_PARAMS = Set.of(
			"f", "sort", "layout", "page.size", "p", "cursor", "format");

	private static final Set<String> LEGACY_Q_KEYS = legacyQKeys();

	private final MessageSource messages;
	private final PortalLayoutService layout;
	private final SearchableObjectService searchableObjectService;
	private final SearchQueryBuilder queryBuilder;
	private final NameHelper nameHelper;

	public ResultsController(
			@Qualifier("currentSite") Site site,
			MessageSource messages,
			PortalLayoutService layout,
			SearchableObjectService searchableObjectService,
			SearchQueryBuilder queryBuilder,
			NameHelper nameHelper) {
		super(site);
		this.messages = messages;
		this.layout = layout;
		this.searchableObjectService = searchableObjectService;
		this.queryBuilder = queryBuilder;
		this.nameHelper = nameHelper;
	}

	@RequestMapping(method = RequestMethod.GET)
	public String results(
			@RequestParam Map<String, String> params,
			@CookieValue(name = "powop", defaultValue = "grid") String view,
			Model model) throws SolrServerException, IOException {
		var title = messages.getMessage("site.results.title", null, site.defaultLocale());
		var response = search(params);
		response.setPage(pageNumber(params.get("p")));

		var form = new SearchForm(params);
		var results = new ResultsPage(response, params.get("f"), sort(params),
				layoutMode(params.getOrDefault("layout", view)), params);
		model.addAttribute("title", title);
		model.addAttribute("layout", layout.resultsPage(title).withoutHeaderAdvancedSearch().withSearch(form));
		model.addAttribute("results", results);
		model.addAttribute("names", nameHelper);
		return "portal/results";
	}

	private SearchResponse search(Map<String, String> params) throws SolrServerException, IOException {
		var searchParams = new HashMap<>(params);
		searchParams.remove("p");
		searchParams.remove("layout");
		searchParams.remove("format");
		var query = buildQuery(searchParams);
		return new ResponseBuilder().buildJsonResponse(searchableObjectService.search(query));
	}

	private SolrQuery buildQuery(Map<String, String> params) {
		if (legacyQuery(params)) {
			return new QueryBuilder(site.defaultQuery(), params).build();
		}
		return queryBuilder.build(site.defaultQuery(), params);
	}

	private boolean legacyQuery(Map<String, String> params) {
		if (legacyQ(params.get(SearchForm.QUERY_PARAM))) {
			return true;
		}
		return params.keySet().stream().anyMatch(key -> !isNewParam(key));
	}

	private boolean isNewParam(String key) {
		if (COMMON_PARAMS.contains(key)) {
			return true;
		}
		if (SearchForm.QUERY_PARAM.equals(key)) {
			return true;
		}
		for (var field : SearchField.values()) {
			if (field.param().equals(key)) {
				return true;
			}
		}
		return false;
	}

	private boolean legacyQ(String q) {
		if (q == null || q.isBlank()) {
			return false;
		}
		if (q.contains(",")) {
			return true;
		}
		var colon = q.indexOf(':');
		if (colon <= 0) {
			return false;
		}
		var key = q.substring(0, colon).trim().toLowerCase();
		return key.contains(".") || LEGACY_Q_KEYS.contains(key);
	}

	private static Set<String> legacyQKeys() {
		var keys = new HashSet<String>();
		for (var key : SolrFieldNameMappings.map.keySet()) {
			keys.add(key.toLowerCase());
		}
		keys.add("any");
		keys.add("names");
		return Set.copyOf(keys);
	}

	private int pageNumber(String value) {
		try {
			return Integer.parseInt(value) + 1;
		} catch (NumberFormatException e) {
			return 1;
		}
	}

	private String sort(Map<String, String> params) {
		var sort = params.get("sort");
		return sort == null || sort.isBlank() ? "relevance" : sort;
	}

	private String layoutMode(String view) {
		return view != null && view.contains("list") ? "list" : "grid";
	}
}
