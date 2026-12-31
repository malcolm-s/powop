package org.powo.portal.controller;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.apache.solr.client.solrj.SolrServerException;
import org.apache.solr.client.solrj.response.SuggesterResponse;
import org.powo.api.SearchableObjectService;
import org.powo.api.TaxonService;
import org.powo.model.constants.TaxonField;
import org.powo.persistence.solr.AutoCompleteBuilder;
import org.powo.persistence.solr.QueryBuilder;
import org.powo.portal.json.SearchResponse;
import org.powo.portal.json.Suggestion;
import org.powo.portal.json.TaxonResponse;
import org.powo.portal.json.ResponseBuilder;
import org.powo.site.Site;
import org.springframework.beans.factory.annotation.Qualifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;

import com.google.common.collect.ImmutableMap;

@Controller
@RequestMapping("/api")
public class ApiController {

	private static final Logger log = LoggerFactory.getLogger(ApiController.class);

	private static final long SUGGESTER_CHECK_INTERVAL_MS = 60_000;

	private final Site site;
	private final SearchableObjectService searchableObjectService;
	private final TaxonService taxonService;

	private volatile List<String> workingSuggesters;

	private volatile long suggesterCheckTime;

	public ApiController(@Qualifier("currentSite") Site site,
			SearchableObjectService searchableObjectService,
			TaxonService taxonService) {
		this.site = site;
		this.searchableObjectService = searchableObjectService;
		this.taxonService = taxonService;
	}

	@RequestMapping(value = {"/1/search", "/2/search"}, method = RequestMethod.GET, produces= {"application/json", "application/xml"})
	public ResponseEntity<SearchResponse> search(@RequestParam Map<String,String> params) throws SolrServerException, IOException {
		var p = params.containsKey("p") ? params.remove("p") : "0";
		var queryBuilder = new QueryBuilder(site.defaultQuery(), params);
		var query = queryBuilder.build();
		var queryResponse = searchableObjectService.search(query);
		var searchResponse = new ResponseBuilder().buildJsonResponse(queryResponse);
		searchResponse.setMessage("If you would like to download and use the POWO data in a conciencious way, "
				+ "please use our official library pykew [https://github.com/RBGKew/pykew].");

		try {
			searchResponse.setPage(Integer.parseInt(p) + 1);
		} catch (NumberFormatException e) { }

		return new ResponseEntity<SearchResponse>(searchResponse, HttpStatus.OK);
	}

	@RequestMapping(value = "/1/suggest", method = RequestMethod.GET, produces={"application/json"})
	public ResponseEntity<List<Suggestion>> suggest(
			@RequestParam(value = "query", required = true) String queryString,
			@RequestParam(value = "page.size", required = false, defaultValue = "5") Integer pageSize
			) throws SolrServerException, IOException {
		var response = autocomplete(queryString, pageSize);
		if (response == null) {
			return ResponseEntity.ok(List.of());
		}
		return ResponseEntity.ok(Suggestion.from(response.getSuggestedTerms()));
	}

	@RequestMapping(value = "/2/suggest", method = RequestMethod.GET, produces={"application/json"})
	public ResponseEntity<SuggesterResponse> suggestRaw(
			@RequestParam(value = "query", required = true) String queryString,
			@RequestParam(value = "page.size", required = false, defaultValue = "5") Integer pageSize
			) throws SolrServerException, IOException {
		var response = autocomplete(queryString, pageSize);
		if (response == null) {
			return null;
		}
		return new ResponseEntity<SuggesterResponse>(response, HttpStatus.OK);
	}

	private SuggesterResponse autocomplete(String queryString, Integer pageSize) throws SolrServerException, IOException {
		var suggesters = workingSuggesters();
		if (suggesters.isEmpty()) {
			return null;
		}
		var query = new AutoCompleteBuilder()
				.setSuggesters(suggesters)
				.pageSize(pageSize)
				.setQuery(queryString)
				.setFilterQuery(site.suggesterFilter())
				.build();
		if (query == null) {
			return null;
		}
		return searchableObjectService.autocomplete(query);
	}

	/*
	 * Check which suggesters are currently built and working in solr.
	 * Each suggester is queried alone, so one broken suggester does not fail the request.
	 */
	private List<String> workingSuggesters() {
		var now = System.currentTimeMillis();
		if (workingSuggesters == null || now - suggesterCheckTime > SUGGESTER_CHECK_INTERVAL_MS) {
			workingSuggesters = checkSuggesters(site.getSuggesters());
			suggesterCheckTime = now;
		}
		return workingSuggesters;
	}

	private List<String> checkSuggesters(List<String> suggesters) {
		var working = new ArrayList<String>();
		for (var suggester : suggesters) {
			try {
				var query = new AutoCompleteBuilder()
						.setSuggesters(List.of(suggester))
						.pageSize(1)
						.setQuery("a")
						.build();
				if (query != null && searchableObjectService.autocomplete(query) != null) {
					working.add(suggester);
				}
			} catch (Exception e) {
				log.warn("Suggester {} is not ready: {}", suggester, e.getMessage());
			}
		}
		return List.copyOf(working);
	}

	@RequestMapping(value = "/1/taxon/{identifier}", method = RequestMethod.GET, produces = {"application/json"})
	public ResponseEntity<TaxonResponse> taxon(@PathVariable String identifier) {
		var taxon = taxonService.find(identifier);
		return new ResponseEntity<TaxonResponse>(new TaxonResponse(taxon), taxon == null ? HttpStatus.NOT_FOUND : HttpStatus.OK);
	}

	@RequestMapping(value = "/2/taxon/{identifier}", method = RequestMethod.GET, produces = {"application/json"})
	public ResponseEntity<Map<String,Object>> taxa(@PathVariable String identifier,
			@RequestParam(required=false) List<TaxonField> fields) {
		var taxon = taxonService.find(identifier);
		Map<String, Object> response = null;
		var status = HttpStatus.OK;
		if (taxon != null) {
			response = new org.powo.portal.json.v2.TaxonResponse(taxon, fields).getOutput();
		} else {
			response = ImmutableMap.<String, Object>of("error", "Not Found");
			status = HttpStatus.NOT_FOUND;
		}

		return new ResponseEntity<Map<String,Object>>(response, status);
	}
}
