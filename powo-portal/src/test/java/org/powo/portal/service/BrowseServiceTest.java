package org.powo.portal.service;

import static org.easymock.EasyMock.anyObject;
import static org.easymock.EasyMock.capture;
import static org.easymock.EasyMock.createMock;
import static org.easymock.EasyMock.expect;
import static org.easymock.EasyMock.replay;
import static org.easymock.EasyMock.verify;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.apache.solr.client.solrj.SolrQuery;
import org.easymock.EasyMock;
import org.apache.solr.client.solrj.response.QueryResponse;
import org.apache.solr.common.SolrDocument;
import org.apache.solr.common.SolrDocumentList;
import org.junit.jupiter.api.Test;
import org.powo.api.SearchableObjectService;
import org.powo.persistence.solr.PowoDefaultQuery;
import org.powo.portal.view.BrowseRank;

class BrowseServiceTest {

	@Test
	void buildsFamilyLinksAndPaginationFromSolr() {
		var searchable = (SearchableObjectService) createMock(SearchableObjectService.class);
		var service = new BrowseService(searchable);
		var response = (QueryResponse) createMock(QueryResponse.class);
		var results = new SolrDocumentList();
		results.setNumFound(120);
		var document = new SolrDocument();
		document.setField("taxon.scientific_name_s_lower", "Asteraceae");
		results.add(document);
		results.add(new SolrDocument());
		var query = EasyMock.<SolrQuery>newCapture();

		expect(searchable.search(capture(query))).andReturn(response);
		expect(response.getResults()).andReturn(results);
		replay(searchable, response);

		var page = service.page(new PowoDefaultQuery(), BrowseRank.FAMILY, 2);

		verify(searchable, response);
		assertEquals(1, page.links().size());
		assertEquals("Asteraceae", page.links().get(0).name());
		assertEquals("/results?q=family%3AAsteraceae", page.links().get(0).url());
		assertEquals(2, page.page());
		assertEquals(3, page.totalPages());
		assertEquals(120, page.total());

		var solrQuery = query.getValue();
		assertEquals(50, solrQuery.getRows());
		assertEquals(50, solrQuery.getStart());
		assertEquals("taxon.scientific_name_sort_s asc,id asc", solrQuery.getSortField());
		var filters = String.join(" AND ", solrQuery.getFilterQueries()).toLowerCase();
		assertTrue(filters.contains("taxon.kingdom_s_lower:plantae"));
		assertTrue(filters.contains("taxon.is_accepted_b:true"));
		assertTrue(filters.contains("taxon.rank_s_lower"));
		assertTrue(filters.contains("family"));
	}

	@Test
	void buildsGenusLinksFromSolr() {
		var searchable = (SearchableObjectService) createMock(SearchableObjectService.class);
		var service = new BrowseService(searchable);
		var response = (QueryResponse) createMock(QueryResponse.class);
		var results = new SolrDocumentList();
		results.setNumFound(75);
		var document = new SolrDocument();
		document.setField("taxon.scientific_name_s_lower", "Carex");
		results.add(document);
		var query = EasyMock.<SolrQuery>newCapture();

		expect(searchable.search(capture(query))).andReturn(response);
		expect(response.getResults()).andReturn(results);
		replay(searchable, response);

		var page = service.page(new PowoDefaultQuery(), BrowseRank.GENUS, 1);

		verify(searchable, response);
		assertEquals(1, page.links().size());
		assertEquals("Carex", page.links().get(0).name());
		assertEquals("/results?q=genus%3ACarex", page.links().get(0).url());
		assertEquals(1, page.page());
		assertEquals(2, page.totalPages());
		assertEquals(75, page.total());

		var solrQuery = query.getValue();
		assertEquals(50, solrQuery.getRows());
		assertEquals(0, solrQuery.getStart());
		assertEquals("taxon.scientific_name_sort_s asc,id asc", solrQuery.getSortField());
		var filters = String.join(" AND ", solrQuery.getFilterQueries()).toLowerCase();
		assertTrue(filters.contains("taxon.kingdom_s_lower:plantae"));
		assertTrue(filters.contains("taxon.is_accepted_b:true"));
		assertTrue(filters.contains("taxon.rank_s_lower"));
		assertTrue(filters.contains("genus"));
	}

	@Test
	void returnsEmptyPageWhenSolrFails() {
		var searchable = (SearchableObjectService) createMock(SearchableObjectService.class);
		var service = new BrowseService(searchable);
		expect(searchable.search(anyObject(SolrQuery.class))).andReturn(null);
		replay(searchable);

		var page = service.page(new PowoDefaultQuery(), BrowseRank.FAMILY, 1);

		verify(searchable);
		assertTrue(page.links().isEmpty());
		assertEquals(1, page.page());
		assertEquals(0, page.totalPages());
		assertEquals(0, page.total());
	}
}
