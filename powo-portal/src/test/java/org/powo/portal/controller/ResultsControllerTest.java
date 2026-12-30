package org.powo.portal.controller;

import static org.easymock.EasyMock.anyObject;
import static org.easymock.EasyMock.capture;
import static org.easymock.EasyMock.createMock;
import static org.easymock.EasyMock.expect;
import static org.easymock.EasyMock.replay;
import static org.easymock.EasyMock.verify;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Locale;

import org.apache.solr.client.solrj.SolrQuery;
import org.apache.solr.client.solrj.response.QueryResponse;
import org.apache.solr.common.SolrDocument;
import org.apache.solr.common.SolrDocumentList;
import org.apache.solr.common.util.NamedList;
import org.apache.solr.common.util.SimpleOrderedMap;
import org.easymock.EasyMock;
import org.junit.jupiter.api.Test;
import org.powo.api.SearchableObjectService;
import org.powo.model.solr.DefaultQueryOption;
import org.powo.portal.search.SearchQueryBuilder;
import org.powo.portal.service.PortalLayoutService;
import org.powo.portal.view.PortalAssets;
import org.powo.portal.view.PortalPage;
import org.powo.portal.view.helpers.NameHelper;
import org.powo.site.Site;
import org.springframework.context.MessageSource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import gg.jte.ContentType;
import gg.jte.TemplateEngine;
import gg.jte.springframework.boot.autoconfigure.JteProperties;
import gg.jte.springframework.boot.autoconfigure.JteViewResolver;

class ResultsControllerTest {

	private static final String TITLE = "Search results | Plants of the World Online | Kew Science";

	private PortalPage layoutPage() {
		return new PortalPage(TITLE, "powo", "Plants of the World Online", "powo-favicon.ico",
				new PortalAssets("<svg></svg>", "css/style.min.css", "js/all.min.js", "", ""));
	}

	private QueryResponse queryResponse() {
		var document = new SolrDocument();
		document.setField("id", "Taxon_1");
		document.setField("taxon.identifier_s", "urn:lsid:ipni.org:names:1-1");
		document.setField("taxon.scientific_name_s_lower", "Aster alpinum");
		document.setField("taxon.family_s_lower", "Asteraceae");
		document.setField("taxon.looks_accepted_b", true);
		document.setField("taxon.is_accepted_b", true);
		document.setField("taxon.kingdom_s_lower", "Plantae");
		document.setField("taxon.rank_s_lower", "species");

		var results = new SolrDocumentList();
		results.add(document);
		results.setNumFound(100);

		var header = new NamedList<Object>();
		var params = new SimpleOrderedMap<Object>();
		params.add("rows", "24");
		header.add("params", params);

		var response = new NamedList<Object>();
		response.add("responseHeader", header);
		response.add("highlighting", new NamedList<Object>());
		response.add("response", results);

		var queryResponse = new QueryResponse();
		queryResponse.setResponse(response);
		return queryResponse;
	}

	private MockMvc mvc(
			Site site,
			MessageSource messages,
			PortalLayoutService layout,
			SearchableObjectService search) {
		var engine = TemplateEngine.createPrecompiled(ContentType.Html);
		var properties = new JteProperties();
		properties.setTemplateSuffix(".jte");
		var resolver = new JteViewResolver(engine, properties);
		var controller = new ResultsController(site, messages, layout, search,
				new SearchQueryBuilder(engine), new NameHelper());
		return MockMvcBuilders.standaloneSetup(controller)
				.setViewResolvers(resolver)
				.build();
	}

	@Test
	void rendersServerLinksForFiltersSortLayoutAndPageSize() throws Exception {
		var site = (Site) createMock(Site.class);
		var layout = (PortalLayoutService) createMock(PortalLayoutService.class);
		var search = (SearchableObjectService) createMock(SearchableObjectService.class);
		var defaultQuery = (DefaultQueryOption) createMock(DefaultQueryOption.class);
		var locale = Locale.UK;

		defaultQuery.add(anyObject(SolrQuery.class));
		expect(site.defaultQuery()).andReturn(defaultQuery);
		expect(site.defaultLocale()).andReturn(locale);
		expect(site.siteId()).andReturn("powo");
		expect(site.canonicalUrl()).andReturn("http://powo.science.kew.org");
		expect(site.favicon()).andReturn("powo-favicon.ico");
		expect(site.kewLogoPath()).andReturn("svg/kew-science-big-logo.svg");
		expect(layout.resultsPage(TITLE)).andReturn(layoutPage());
		expect(search.search(anyObject(SolrQuery.class))).andReturn(queryResponse());
		var messages = (MessageSource) createMock(MessageSource.class);
		expect(messages.getMessage("site.results.title", null, locale)).andReturn(TITLE);
		replay(site, layout, search, defaultQuery, messages);

		var mvc = mvc(site, messages, layout, search);

		mvc
				.perform(get("/results")
						.param("q", "family:Asteraceae")
						.param("f", "accepted_names")
						.param("sort", "name_asc")
						.param("layout", "list"))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("f=accepted_names%2Chas_images")))
				.andExpect(content().string(containsString("class=\"facet accepted_names selected\"")))
				.andExpect(content().string(containsString("layout=grid")))
				.andExpect(content().string(containsString("class=\"grid grid--rows\"")))
				.andExpect(content().string(containsString("name=\"page.size\"")))
				.andExpect(content().string(containsString("value=\"family:Asteraceae\"")))
				.andExpect(content().string(containsString("Next")))
				.andExpect(content().string(containsString("Page 1 of 5")))
				.andExpect(content().string(containsString("Sorted alphabetically ascending")))
				.andExpect(content().string(not(containsString("window.siteData"))));

		verify(site, layout, search, defaultQuery, messages);
	}

	@Test
	void usesSeparateSearchFieldsForNewFormParams() throws Exception {
		var site = (Site) createMock(Site.class);
		var layout = (PortalLayoutService) createMock(PortalLayoutService.class);
		var search = (SearchableObjectService) createMock(SearchableObjectService.class);
		var defaultQuery = (DefaultQueryOption) createMock(DefaultQueryOption.class);
		var captured = EasyMock.<SolrQuery>newCapture();
		var locale = Locale.UK;

		defaultQuery.add(anyObject(SolrQuery.class));
		expect(site.defaultQuery()).andReturn(defaultQuery);
		expect(site.defaultLocale()).andReturn(locale);
		expect(site.siteId()).andReturn("powo");
		expect(site.canonicalUrl()).andReturn("http://powo.science.kew.org");
		expect(site.favicon()).andReturn("powo-favicon.ico");
		expect(site.kewLogoPath()).andReturn("svg/kew-science-big-logo.svg");
		expect(layout.resultsPage(TITLE)).andReturn(layoutPage());
		expect(search.search(capture(captured))).andReturn(queryResponse());
		var messages = (MessageSource) createMock(MessageSource.class);
		expect(messages.getMessage("site.results.title", null, locale)).andReturn(TITLE);
		replay(site, layout, search, defaultQuery, messages);

		var mvc = mvc(site, messages, layout, search);

		mvc
				.perform(get("/results")
						.param("q", "passion")
						.param("family", "Passifloraceae")
						.param("name", "Passiflora")
						.param("location", "Southern South America"))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("name=\"family\"")))
				.andExpect(content().string(containsString("value=\"Passifloraceae\"")))
				.andExpect(content().string(containsString("value=\"Passiflora\"")))
				.andExpect(content().string(containsString("value=\"passion\"")))
				.andExpect(content().string(containsString("class=\"advanced-search\" open")))
				.andExpect(content().string(containsString("family=Passifloraceae")));

		var query = captured.getValue();
		assertTrue(query.getQuery().contains("taxon.family_s_lower:\"Passifloraceae\""));
		assertTrue(query.getQuery().contains("taxon.scientific_name_s_lower:\"Passiflora\""));
		assertTrue(query.getQuery().contains("taxon.scientific_name_s_lower:\"passion\""));

		verify(site, layout, search, defaultQuery, messages);
	}
}
