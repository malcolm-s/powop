package org.powo.service.impl;

import java.io.IOException;

import jakarta.persistence.EntityManager;

import org.apache.solr.client.solrj.SolrClient;
import org.apache.solr.client.solrj.SolrQuery;
import org.apache.solr.client.solrj.SolrServerException;
import org.apache.solr.client.solrj.response.QueryResponse;
import org.apache.solr.client.solrj.response.SuggesterResponse;
import org.apache.solr.common.SolrDocument;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.powo.model.Base;
import org.powo.pager.DefaultPageImpl;
import org.powo.pager.Page;
import org.springframework.transaction.annotation.Transactional;

/**
 * Solr query and entity loading logic shared by search services.
 */
public class SolrSearchSupport<T extends Base> {

	private static final Logger logger = LoggerFactory.getLogger(SolrSearchSupport.class);

	private final SolrClient solrClient;

	private final EntityManager entityManager;

	private final Class<T> entityType;

	public SolrSearchSupport(SolrClient solrClient, EntityManager entityManager, Class<T> entityType) {
		this.solrClient = solrClient;
		this.entityManager = entityManager;
		this.entityType = entityType;
	}

	@Transactional(readOnly = true)
	public QueryResponse search(SolrQuery solrQuery) {
		if (solrQuery == null) {
			return null;
		}
		try {
			return solrClient.query(solrQuery);
		} catch (IOException | SolrServerException e) {
			logger.error("Error querying solr server: ", e);
			return null;
		}
	}

	@Transactional(readOnly = true)
	public Page<T> searchObjects(SolrQuery query) throws SolrServerException, IOException {
		var response = solrClient.query(query);
		var results = response.getResults().stream()
				.map(this::loadObjectForDocument)
				.filter(java.util.Objects::nonNull)
				.toList();
		var pageSize = query.getRows() == null ? Page.DEFAULT_PAGE_SIZE : query.getRows();
		var pageNumber = query.getStart() == null ? 0 : query.getStart() / pageSize;
		return new DefaultPageImpl<>(results, pageNumber, pageSize);
	}

	@Transactional(readOnly = true)
	public SuggesterResponse autocomplete(SolrQuery query) throws SolrServerException, IOException {
		return solrClient.query(query).getSuggesterResponse();
	}

	@Transactional(readOnly = true)
	public Page<SolrDocument> searchForDocuments(SolrQuery solrQuery) throws SolrServerException, IOException {
		var response = solrClient.query(solrQuery);
		var pageSize = solrQuery.getRows() == null ? Page.DEFAULT_PAGE_SIZE : solrQuery.getRows();
		var pageNumber = solrQuery.getStart() == null ? 0 : solrQuery.getStart() / pageSize;
		return new DefaultPageImpl<>(response.getResults(), pageNumber, pageSize);
	}

	@Transactional(readOnly = true)
	public T loadObjectForDocument(SolrDocument solrDocument) {
		try {
			var clazz = Class.forName((String) solrDocument.getFieldValue("base.class_s")).asSubclass(Base.class);
			var id = (Number) solrDocument.getFieldValue("base.id_l");
			return entityType.cast(entityManager.find(clazz, id.longValue()));
		} catch (ClassNotFoundException e) {
			throw new RuntimeException("Could not instantiate search result", e);
		}
	}
}
