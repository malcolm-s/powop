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

import org.apache.solr.client.solrj.SolrClient;
import org.hibernate.SessionFactory;
import org.powo.model.hibernate.Fetch;
import org.powo.model.registry.Resource;
import org.powo.persistence.dao.ResourceDao;
import org.springframework.stereotype.Repository;

@Repository
public class ResourceDaoImpl extends SearchableDaoImpl<Resource> implements ResourceDao {

	public ResourceDaoImpl(SessionFactory sessionFactory, SolrClient solrClient) {
		super(Resource.class, sessionFactory, solrClient);
	}

	/**
	 * @param profile Set the profile name
	 * @return the fetch profile
	 */
	@Override
	public final Fetch[] getProfile(final String profile) {
		return new Fetch[] {};
	}

	@Override
	protected boolean isSearchableObject() {
		return false;
	}
}
