package org.powo.persistence.hibernate;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

import org.apache.solr.client.solrj.SolrClient;
import org.apache.solr.client.solrj.SolrRequest;
import org.apache.solr.client.solrj.response.UpdateResponse;
import org.apache.solr.common.SolrInputDocument;
import org.apache.solr.common.util.NamedList;
import org.easymock.EasyMock;
import org.junit.jupiter.api.Test;
import org.powo.model.Searchable;
import org.springframework.context.ApplicationContext;

public class SolrIndexingInterceptorTest {

	@Test
	public void indexObjectsSkipsEmptyCollection() {
		var client = new StubSolrClient(0);
		var interceptor = new SolrIndexingInterceptor(client, null);
		assertDoesNotThrow(() -> interceptor.indexObjects(List.of()));
		assertEquals(0, client.added, "Empty collection should not send an update to Solr");
	}

	@Test
	public void indexObjectsAddsAndCommitsDocuments() {
		var client = new StubSolrClient(0);
		var searchable = EasyMock.<Searchable>createMock(Searchable.class);
		EasyMock.expect(searchable.toSolrInputDocument(EasyMock.<ApplicationContext>isNull()))
				.andReturn(new SolrInputDocument());
		EasyMock.replay(searchable);
		var interceptor = new SolrIndexingInterceptor(client, null);

		interceptor.indexObjects(List.of(searchable));

		assertEquals(1, client.added, "Documents should be sent to Solr");
		assertEquals(1, client.committed, "Update should be committed");
		assertEquals(0, client.rolledBack, "Successful update should not roll back");
		EasyMock.verify(searchable);
	}

	@Test
	public void indexObjectsRollsBackFailedUpdate() {
		var client = new StubSolrClient(1);
		var searchable = EasyMock.<Searchable>createMock(Searchable.class);
		EasyMock.expect(searchable.toSolrInputDocument(EasyMock.<ApplicationContext>isNull()))
				.andReturn(new SolrInputDocument());
		EasyMock.replay(searchable);
		var interceptor = new SolrIndexingInterceptor(client, null);

		interceptor.indexObjects(List.of(searchable));

		assertEquals(1, client.added, "Documents should be sent to Solr");
		assertEquals(0, client.committed, "Failed update should not be committed");
		assertEquals(1, client.rolledBack, "Failed update should be rolled back");
		EasyMock.verify(searchable);
	}

	@Test
	public void indexObjectIndexesSingleDocument() {
		var client = new StubSolrClient(0);
		var searchable = EasyMock.<Searchable>createMock(Searchable.class);
		EasyMock.expect(searchable.toSolrInputDocument(EasyMock.<ApplicationContext>isNull()))
				.andReturn(new SolrInputDocument());
		EasyMock.replay(searchable);
		var interceptor = new SolrIndexingInterceptor(client, null);

		interceptor.indexObject(searchable);

		assertEquals(1, client.added, "Document should be sent to Solr");
		EasyMock.verify(searchable);
	}

	@Test
	public void deleteObjectDeletesAndCommits() {
		var client = new StubSolrClient(0);
		var searchable = EasyMock.<Searchable>createMock(Searchable.class);
		EasyMock.expect(searchable.getDocumentId()).andReturn("Taxon_1");
		EasyMock.replay(searchable);
		var interceptor = new SolrIndexingInterceptor(client, null);

		interceptor.deleteObject(searchable);

		assertEquals(List.of("Taxon_1"), client.deleted, "Document should be deleted by id");
		assertEquals(1, client.committed, "Delete should be committed");
		EasyMock.verify(searchable);
	}

	private static UpdateResponse updateResponse(int status) {
		var header = new NamedList<Object>();
		header.add("status", status);
		var values = new NamedList<Object>();
		values.add("responseHeader", header);
		var response = new UpdateResponse();
		response.setResponse(values);
		return response;
	}

	private static class StubSolrClient extends SolrClient {

		private final int status;
		private int added;
		private int committed;
		private int rolledBack;
		private final List<String> deleted = new ArrayList<>();

		StubSolrClient(int status) {
			this.status = status;
		}

		@Override
		public UpdateResponse add(Collection<SolrInputDocument> docs) {
			added++;
			return updateResponse(status);
		}

		@Override
		public UpdateResponse commit(boolean waitFlush, boolean waitSearcher) {
			committed++;
			return updateResponse(0);
		}

		@Override
		public UpdateResponse rollback() {
			rolledBack++;
			return updateResponse(0);
		}

		@Override
		public UpdateResponse deleteById(String id) {
			deleted.add(id);
			return updateResponse(0);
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
