/*
 * This is eMonocot, a global online biodiversity information resource.
 *
 * Copyright © 2011–2015 The Board of Trustees of the Royal Botanic Gardens, Kew and The University of Oxford
 *
 * eMonocot is free software: you can redistribute it and/or modify it under the terms of the
 * GNU Affero General Public License as published by the Free Software Foundation, either version 3
 * of the License, or (at your option) any later version.
 *
 * eMonocot is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even
 * the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Affero General Public License for more details.
 *
 * The complete text of the GNU Affero General Public License is in the source repository as the file
 * ‘COPYING’.  It is also available from <http://www.gnu.org/licenses/>.
 */
package org.powo.service.impl;

import java.io.IOException;

import jakarta.persistence.EntityManager;

import org.apache.solr.client.solrj.SolrClient;
import org.apache.solr.client.solrj.SolrQuery;
import org.apache.solr.client.solrj.SolrServerException;
import org.apache.solr.client.solrj.response.QueryResponse;
import org.apache.solr.client.solrj.response.SuggesterResponse;
import org.apache.solr.common.SolrDocument;
import org.powo.api.SearchableService;
import org.powo.model.Base;
import org.powo.model.Searchable;
import org.powo.pager.Page;
import org.powo.persistence.hibernate.SolrIndexingInterceptor;
import org.powo.persistence.repository.BaseRepository;
import org.springframework.transaction.annotation.Transactional;

/**
 * @author ben
 *
 * @param <T>
 *            the type of object provided by this service
 * @param <R>
 *            the repository used by this service
 */
public abstract class SearchableServiceImpl<T extends Base, R extends BaseRepository<T>>
		extends ServiceImpl<T, R> implements SearchableService<T> {

	private final SolrIndexingInterceptor solrIndexingInterceptor;

	private final SolrSearchSupport<T> solrSupport;

	protected SearchableServiceImpl(R repository, Class<T> type, SolrClient solrClient,
			EntityManager entityManager, SolrIndexingInterceptor solrIndexingInterceptor) {
		super(repository, type);
		this.solrIndexingInterceptor = solrIndexingInterceptor;
		this.solrSupport = new SolrSearchSupport<>(solrClient, entityManager, type);
	}

	@Override
	@Transactional(readOnly = true)
	public QueryResponse search(SolrQuery query) {
		return solrSupport.search(query);
	}

	@Override
	@Transactional(readOnly = true)
	public Page<T> searchObjects(SolrQuery query) throws SolrServerException, IOException {
		return solrSupport.searchObjects(query);
	}

	@Override
	@Transactional(readOnly = true)
	public SuggesterResponse autocomplete(SolrQuery query) throws SolrServerException, IOException {
		return solrSupport.autocomplete(query);
	}

	@Override
	@Transactional(readOnly = true)
	public Page<SolrDocument> searchForDocuments(SolrQuery query) throws SolrServerException, IOException {
		return solrSupport.searchForDocuments(query);
	}

	@Override
	@Transactional(readOnly = true)
	public T loadObjectForDocument(SolrDocument solrDocument) {
		return solrSupport.loadObjectForDocument(solrDocument);
	}

	@Override
	@Transactional(readOnly = true)
	public void index(Long id) {
		var t = load(id);
		solrIndexingInterceptor.indexObject((Searchable) t);
	}
}
