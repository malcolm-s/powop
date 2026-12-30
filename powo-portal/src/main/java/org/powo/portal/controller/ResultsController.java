package org.powo.portal.controller;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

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

		var results = new ResultsPage(response, params.get("f"), sort(params),
				layoutMode(params.getOrDefault("layout", view)), params);
		model.addAttribute("title", title);
		model.addAttribute("layout", layout.resultsPage(title));
		model.addAttribute("results", results);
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
}
