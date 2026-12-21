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

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

import jakarta.persistence.NonUniqueResultException;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Root;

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
		var matches = new ArrayList<SearchableObject>();
		for (var entity : getSession().getMetamodel().getEntities()) {
			var javaType = entity.getJavaType();
			if (SearchableObject.class.isAssignableFrom(javaType)) {
				var searchableType = javaType.asSubclass(SearchableObject.class);
				var candidate = findByType(searchableType, identifier, fetch);
				if (candidate != null) {
					matches.add(candidate);
				}
			}
		}
		if (matches.size() > 1) {
			throw new NonUniqueResultException();
		}
		return matches.isEmpty() ? null : matches.get(0);
	}

	@SuppressWarnings({"unchecked", "rawtypes"})
	private <E extends SearchableObject> E findByType(final Class<E> type, final String identifier, final String fetch) {
		var builder = getSession().getCriteriaBuilder();
		var criteria = builder.createQuery(type);
		var root = criteria.from(type);
		criteria.select(root);
		criteria.where(builder.equal(root.get("identifier"), identifier));
		enableProfilePreQuery((Root) root, (CriteriaQuery) criteria, fetch);
		var results = getSession().createQuery(criteria).setMaxResults(2).getResultList();
		if (results.size() > 1) {
			throw new NonUniqueResultException();
		}
		var t = results.isEmpty() ? null : results.get(0);
		enableProfilePostQuery(t, fetch);
		return t;
	}
}
