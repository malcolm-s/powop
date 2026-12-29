package org.powo.portal.controller;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

import org.apache.solr.client.solrj.SolrServerException;
import org.powo.api.SearchableObjectService;
import org.powo.persistence.solr.QueryBuilder;
import org.powo.portal.json.ResponseBuilder;
import org.powo.portal.json.SearchResponse;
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
import org.springframework.web.util.UriComponentsBuilder;

@Controller
@RequestMapping("/results")
public class ResultsController extends LayoutController {

	private final MessageSource messages;
	private final PortalLayoutService layout;
	private final SearchableObjectService searchableObjectService;
	private final NameHelper nameHelper;

	public ResultsController(
			@Qualifier("currentSite") Site site,
			MessageSource messages,
			PortalLayoutService layout,
			SearchableObjectService searchableObjectService,
			NameHelper nameHelper) {
		super(site);
		this.messages = messages;
		this.layout = layout;
		this.searchableObjectService = searchableObjectService;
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

		var firstPageUrl = pageUrl(params, "*", "0");
		model.addAttribute("title", title);
		model.addAttribute("layout", layout.resultsPage(title));
		model.addAttribute("results", new ResultsPage(response, params.get("f"), sort(params),
				layoutMode(view), firstPageUrl, nextPageUrl(params, response)));
		model.addAttribute("names", nameHelper);
		return "portal/results";
	}

	private SearchResponse search(Map<String, String> params) throws SolrServerException, IOException {
		var searchParams = new HashMap<>(params);
		searchParams.remove("p");
		searchParams.remove("layout");
		searchParams.remove("format");
		var query = new QueryBuilder(site.defaultQuery(), searchParams).build();
		return new ResponseBuilder().buildJsonResponse(searchableObjectService.search(query));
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

	private String nextPageUrl(Map<String, String> params, SearchResponse response) {
		if (response.getCursor() == null || response.getTotalPages() == null || response.getPage() == null) {
			return null;
		}
		if (response.getPage() >= response.getTotalPages()) {
			return null;
		}
		return pageUrl(params, response.getCursor(), String.valueOf(response.getPage()));
	}

	private String pageUrl(Map<String, String> params, String cursor, String page) {
		var builder = UriComponentsBuilder.fromPath("/results");
		var excluded = Set.of("cursor", "p", "layout", "format");
		params.forEach((key, value) -> {
			if (!excluded.contains(key) && value != null && !value.isEmpty()) {
				builder.queryParam(key, value);
			}
		});
		builder.queryParam("cursor", cursor);
		builder.queryParam("p", page);
		return builder.encode().build().toUriString();
	}
}
