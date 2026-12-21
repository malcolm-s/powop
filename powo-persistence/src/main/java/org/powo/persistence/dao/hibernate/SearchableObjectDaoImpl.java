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
package org.powo.persistence.dao.hibernate;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import jakarta.persistence.NonUniqueResultException;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.metamodel.EntityType;

import org.apache.solr.client.solrj.SolrClient;
import org.hibernate.SessionFactory;
import org.hibernate.FetchMode;
import org.powo.model.SearchableObject;
import org.powo.model.hibernate.Fetch;
import org.powo.persistence.dao.SearchableObjectDao;
import org.springframework.stereotype.Repository;

/**
 * @author jk00kg
 */
@Repository
public class SearchableObjectDaoImpl extends
SearchableDaoImpl<SearchableObject> implements SearchableObjectDao {

	/**
	 *
	 */
	private static Map<String, Fetch[]> FETCH_PROFILES;

	static {
		FETCH_PROFILES = new HashMap<String, Fetch[]>();
		FETCH_PROFILES.put("taxon-with-image", new Fetch[] {
				new Fetch("image", FetchMode.SELECT),
				new Fetch("acceptedNameUsage", FetchMode.SELECT),
				new Fetch("taxon", FetchMode.SELECT)});
	}

	/**
	 *
	 */
	public SearchableObjectDaoImpl(SessionFactory sessionFactory, SolrClient solrClient) {
		super(SearchableObject.class, sessionFactory, solrClient);
	}

	@Override
	protected final Fetch[] getProfile(final String profile) {
		return SearchableObjectDaoImpl.FETCH_PROFILES.get(profile);
	}

	@Override
	public SearchableObject find(final String identifier, final String fetch) {
		SearchableObject match = null;
		for (EntityType<?> entity : getSession().getMetamodel().getEntities()) {
			Class<?> javaType = entity.getJavaType();
			if (SearchableObject.class.isAssignableFrom(javaType)) {
				Class<? extends SearchableObject> searchableType = javaType.asSubclass(SearchableObject.class);
				SearchableObject candidate = findByType(searchableType, identifier, fetch);
				if (candidate != null) {
					if (match != null) {
						throw new NonUniqueResultException();
					}
					match = candidate;
				}
			}
		}
		return match;
	}

	@SuppressWarnings({"unchecked", "rawtypes"})
	private <E extends SearchableObject> E findByType(final Class<E> type, final String identifier, final String fetch) {
		CriteriaBuilder builder = getSession().getCriteriaBuilder();
		CriteriaQuery<E> criteria = builder.createQuery(type);
		Root<E> root = criteria.from(type);
		criteria.select(root);
		criteria.where(builder.equal(root.get("identifier"), identifier));
		enableProfilePreQuery((Root) root, (CriteriaQuery) criteria, fetch);
		List<E> results = getSession().createQuery(criteria).setMaxResults(2).getResultList();
		if (results.size() > 1) {
			throw new NonUniqueResultException();
		}
		E t = results.isEmpty() ? null : results.get(0);
		enableProfilePostQuery(t, fetch);
		return t;
	}
}
