package org.powo.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.util.List;

import jakarta.persistence.EntityManager;

import org.apache.solr.client.solrj.SolrClient;
import org.apache.solr.client.solrj.SolrQuery;
import org.apache.solr.client.solrj.SolrRequest;
import org.apache.solr.client.solrj.SolrServerException;
import org.apache.solr.client.solrj.response.QueryResponse;
import org.apache.solr.common.SolrDocument;
import org.apache.solr.common.SolrDocumentList;
import org.apache.solr.common.params.SolrParams;
import org.apache.solr.common.util.NamedList;
import org.easymock.EasyMock;
import org.junit.jupiter.api.Test;
import org.powo.model.Image;
import org.powo.model.SearchableObject;
import org.powo.model.Taxon;

public class SolrSearchSupportTest {

	@Test
	public void searchReturnsNullForNullQuery() {
		var support = new SolrSearchSupport<Taxon>(new StubSolrClient(null, null), null, Taxon.class);
		assertNull(support.search(null), "Null query should return null");
	}

	@Test
	public void searchReturnsResponse() {
		var response = responseWith(new SolrDocumentList());
		var support = new SolrSearchSupport<Taxon>(new StubSolrClient(response, null), null, Taxon.class);
		assertSame(response, support.search(new SolrQuery("*:*")), "Response should be returned");
	}

	@Test
	public void searchReturnsNullOnIOException() {
		var support = new SolrSearchSupport<Taxon>(
				new StubSolrClient(null, new IOException("offline")), null, Taxon.class);
		assertNull(support.search(new SolrQuery("*:*")), "Solr errors should return null");
	}

	@Test
	public void searchObjectsLoadsEntitiesAndUsesPaging() throws Exception {
		var entityManager = EasyMock.<EntityManager>createMock(EntityManager.class);
		var taxon = new Taxon();
		taxon.setIdentifier("taxon-1");
		var document = documentFor(Taxon.class, 1L);
		EasyMock.expect(entityManager.find(Taxon.class, 1L)).andReturn(taxon);
		EasyMock.replay(entityManager);

		var support = new SolrSearchSupport<Taxon>(
				new StubSolrClient(responseWith(documentList(document)), null), entityManager, Taxon.class);
		var query = new SolrQuery("*:*");
		query.setRows(10);
		query.setStart(20);
		var page = support.searchObjects(query);
		assertEquals(2, page.getPage(), "Page number should come from start and rows");
		assertEquals(10, page.getPerPage(), "Page size should come from rows");
		assertEquals(List.of(taxon), page.getResults(), "Search result entity should be loaded");
		EasyMock.verify(entityManager);
	}

	@Test
	public void searchObjectsSkipsMissingEntities() throws Exception {
		var entityManager = EasyMock.<EntityManager>createMock(EntityManager.class);
		var document = documentFor(Taxon.class, 5L);
		EasyMock.expect(entityManager.find(Taxon.class, 5L)).andReturn(null);
		EasyMock.replay(entityManager);

		var support = new SolrSearchSupport<Taxon>(
				new StubSolrClient(responseWith(documentList(document)), null), entityManager, Taxon.class);
		var query = new SolrQuery("*:*");
		query.setRows(5);
		var page = support.searchObjects(query);
		assertTrue(page.getResults().isEmpty(), "Missing entities should be skipped");
		EasyMock.verify(entityManager);
	}

	@Test
	public void searchObjectsDefaultsPagingWhenUnset() throws Exception {
		var entityManager = EasyMock.<EntityManager>createMock(EntityManager.class);
		EasyMock.replay(entityManager);
		var support = new SolrSearchSupport<Taxon>(
				new StubSolrClient(responseWith(new SolrDocumentList()), null), entityManager, Taxon.class);
		var page = support.searchObjects(new SolrQuery("*:*"));
		assertEquals(0, page.getPage(), "Page should default to zero");
		assertEquals(24, page.getPerPage(), "Page size should default to 24");
		assertTrue(page.getResults().isEmpty(), "Empty response should give an empty page");
	}

	@Test
	public void searchForDocumentsReturnsDocuments() throws Exception {
		var document = documentFor(Taxon.class, 1L);
		var support = new SolrSearchSupport<Taxon>(
				new StubSolrClient(responseWith(documentList(document)), null), null, Taxon.class);
		var query = new SolrQuery("*:*");
		query.setRows(5);
		query.setStart(10);
		var page = support.searchForDocuments(query);
		assertEquals(2, page.getPage(), "Page number should come from start and rows");
		assertEquals(5, page.getPerPage(), "Page size should come from rows");
		assertEquals(1, page.getResults().size(), "Document should be returned");
		assertSame(document, page.getResults().get(0), "Returned document should match response");
	}

	@Test
	public void searchForDocumentsDefaultsPagingWhenUnset() throws Exception {
		var support = new SolrSearchSupport<Taxon>(
				new StubSolrClient(responseWith(new SolrDocumentList()), null), null, Taxon.class);
		var page = support.searchForDocuments(new SolrQuery("*:*"));
		assertEquals(0, page.getPage(), "Page should default to zero");
		assertEquals(24, page.getPerPage(), "Page size should default to 24");
		assertTrue(page.getResults().isEmpty(), "Empty response should give an empty page");
	}

	@Test
	public void loadObjectForDocumentFindsEntity() {
		var entityManager = EasyMock.<EntityManager>createMock(EntityManager.class);
		var taxon = new Taxon();
		EasyMock.expect(entityManager.find(Taxon.class, 3L)).andReturn(taxon);
		EasyMock.replay(entityManager);

		var support = new SolrSearchSupport<Taxon>(new StubSolrClient(null, null), entityManager, Taxon.class);
		assertSame(taxon, support.loadObjectForDocument(documentFor(Taxon.class, 3L)),
				"Entity should be loaded by class and id");
		EasyMock.verify(entityManager);
	}

	@Test
	public void loadObjectForDocumentAcceptsSubtypeForSupertypeService() {
		var entityManager = EasyMock.<EntityManager>createMock(EntityManager.class);
		var taxon = new Taxon();
		EasyMock.expect(entityManager.find(Taxon.class, 4L)).andReturn(taxon);
		EasyMock.replay(entityManager);

		var support = new SolrSearchSupport<SearchableObject>(
				new StubSolrClient(null, null), entityManager, SearchableObject.class);
		assertSame(taxon, support.loadObjectForDocument(documentFor(Taxon.class, 4L)),
				"Entity should load when it is a subtype of the service type");
		EasyMock.verify(entityManager);
	}

	@Test
	public void loadObjectForDocumentRejectsClassOutsideServiceType() {
		var entityManager = EasyMock.<EntityManager>createMock(EntityManager.class);
		var image = new Image();
		EasyMock.expect(entityManager.find(Image.class, 5L)).andReturn(image);
		EasyMock.replay(entityManager);

		var support = new SolrSearchSupport<Taxon>(
				new StubSolrClient(null, null), entityManager, Taxon.class);
		assertThrows(ClassCastException.class,
				() -> support.loadObjectForDocument(documentFor(Image.class, 5L)));
		EasyMock.verify(entityManager);
	}

	@Test
	public void loadObjectForDocumentRejectsUnknownClass() {
		var support = new SolrSearchSupport<Taxon>(new StubSolrClient(null, null), null, Taxon.class);
		var document = new SolrDocument();
		document.setField("base.class_s", "org.powo.DoesNotExist");
		document.setField("base.id_l", 1L);
		var exception = assertThrows(RuntimeException.class,
				() -> support.loadObjectForDocument(document));
		assertTrue(exception.getMessage().contains("Could not instantiate search result"));
	}

	private static SolrDocument documentFor(Class<?> type, long id) {
		var document = new SolrDocument();
		document.setField("base.class_s", type.getName());
		document.setField("base.id_l", id);
		return document;
	}

	private static SolrDocumentList documentList(SolrDocument... documents) {
		var list = new SolrDocumentList();
		for (var document : documents) {
			list.add(document);
		}
		return list;
	}

	private static QueryResponse responseWith(SolrDocumentList documents) {
		var response = new QueryResponse();
		var values = new NamedList<Object>();
		values.add("response", documents);
		response.setResponse(values);
		return response;
	}

	private static class StubSolrClient extends SolrClient {

		private final QueryResponse response;
		private final IOException exception;

		StubSolrClient(QueryResponse response, IOException exception) {
			this.response = response;
			this.exception = exception;
		}

		@Override
		public QueryResponse query(SolrParams params) throws SolrServerException, IOException {
			if (exception != null) {
				throw exception;
			}
			return response;
		}

		@Override
		public NamedList<Object> request(SolrRequest request, String collection) {
			return null;
		}

		@Override
		public void close() {
		}
	}
}
