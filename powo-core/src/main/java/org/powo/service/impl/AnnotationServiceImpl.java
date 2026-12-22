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

import jakarta.persistence.EntityManager;

import org.apache.solr.client.solrj.SolrClient;
import org.powo.api.AnnotationService;
import org.powo.model.Annotation;
import org.powo.model.constants.RecordType;
import org.powo.persistence.hibernate.SolrIndexingInterceptor;
import org.powo.persistence.repository.AnnotationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * @author ben
 */
@Service
public class AnnotationServiceImpl extends SearchableServiceImpl<Annotation, AnnotationRepository>
		implements AnnotationService {

	public AnnotationServiceImpl(AnnotationRepository repository, SolrClient solrClient,
			EntityManager entityManager, SolrIndexingInterceptor solrIndexingInterceptor) {
		super(repository, Annotation.class, solrClient, entityManager, solrIndexingInterceptor);
	}

	@Override
	@Transactional(readOnly = true)
	public Annotation findAnnotation(RecordType recordType, Long id, Long jobId) {
		var type = recordType == null ? RecordType.Taxon : recordType;
		return repository.findAnnotation(type.name(), id, jobId).orElse(null);
	}
}
