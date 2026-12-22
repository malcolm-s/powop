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
package org.powo.api;

import java.io.IOException;

import org.apache.solr.client.solrj.SolrQuery;
import org.apache.solr.client.solrj.SolrServerException;
import org.apache.solr.client.solrj.response.QueryResponse;
import org.apache.solr.client.solrj.response.SuggesterResponse;
import org.apache.solr.common.SolrDocument;
import org.powo.model.Base;
import org.powo.pager.Page;

/**
 * Solr search operations shared by searchable entity services and the
 * polymorphic searchable object service.
 *
 * @param <T> the type of object returned by search results
 */
public interface SolrSearchService<T extends Base> {

	QueryResponse search(SolrQuery solrQuery);

	Page<T> searchObjects(SolrQuery query) throws SolrServerException, IOException;

	SuggesterResponse autocomplete(SolrQuery query) throws SolrServerException, IOException;

	Page<SolrDocument> searchForDocuments(SolrQuery query) throws SolrServerException, IOException;

	T loadObjectForDocument(SolrDocument solrDocument);
}
