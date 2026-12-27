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

class FamilyBrowseServiceTest {

	@Test
	void buildsFamilyLinksAndPaginationFromSolr() {
		var searchable = (SearchableObjectService) createMock(SearchableObjectService.class);
		var service = new FamilyBrowseService(searchable);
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

		var page = service.page(new PowoDefaultQuery(), 2);

		verify(searchable, response);
		assertEquals(1, page.families().size());
		assertEquals("Asteraceae", page.families().get(0).name());
		assertEquals("/results?q=family%3AAsteraceae", page.families().get(0).url());
		assertEquals(2, page.page());
		assertEquals(3, page.totalPages());
		assertEquals(120, page.totalFamilies());

		var solrQuery = query.getValue();
		assertEquals(50, solrQuery.getRows());
		assertEquals(50, solrQuery.getStart());
		assertTrue(solrQuery.getSortField().contains("sortable"));
		var filters = String.join(" AND ", solrQuery.getFilterQueries());
		assertTrue(filters.contains("taxon.kingdom_s_lower:Plantae"));
		assertTrue(filters.contains("taxon.is_accepted_b:true"));
		assertTrue(filters.contains("taxon.rank_s_lower"));
	}

	@Test
	void returnsEmptyPageWhenSolrFails() {
		var searchable = (SearchableObjectService) createMock(SearchableObjectService.class);
		var service = new FamilyBrowseService(searchable);
		expect(searchable.search(anyObject(SolrQuery.class))).andReturn(null);
		replay(searchable);

		var page = service.page(new PowoDefaultQuery(), 1);

		verify(searchable);
		assertTrue(page.families().isEmpty());
		assertEquals(1, page.page());
		assertEquals(0, page.totalPages());
		assertEquals(0, page.totalFamilies());
	}
}
