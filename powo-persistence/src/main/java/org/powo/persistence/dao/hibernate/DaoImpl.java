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
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Map;

import jakarta.persistence.NonUniqueResultException;
import jakarta.persistence.TypedQuery;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.FetchParent;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Root;

import org.hibernate.SessionFactory;
import org.apache.commons.beanutils.PropertyUtils;
import org.hibernate.FetchMode;
import org.hibernate.Session;
import org.hibernate.collection.spi.PersistentCollection;
import org.hibernate.proxy.HibernateProxy;
import org.hibernate.proxy.LazyInitializer;
import org.powo.model.Base;
import org.powo.model.exception.NotFoundException;
import org.powo.model.hibernate.Fetch;
import org.powo.persistence.dao.Dao;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.transaction.annotation.Transactional;

/**
 *
 * @author ben
 *
 * @param <T>
 *            the type of object managed by this dao
 */
@Transactional
public abstract class DaoImpl<T extends Base> implements Dao<T> {

	private final Logger logger = LoggerFactory.getLogger(DaoImpl.class);

	private final SessionFactory sessionFactory;

	/**
	 *
	 * @param profile
	 *            Set the name of the profile
	 * @return a list of Fetch instances
	 */
	protected abstract Fetch[] getProfile(String profile);

	/**
	 *
	 * @param criteria
	 *            Set a Criteria instance
	 * @param fetch
	 *            Set the name of the fetch profile
	 * @return true if the criteria have been set, false otherwise
	 */
	protected boolean enableProfilePreQuery(final Root<T> root, final CriteriaQuery<T> criteria, final String fetch) {
		boolean setCriteria = false;
		if (fetch != null) {
			var profile = getProfile(fetch);
			if (profile != null) {
				for (var f : profile) {
					if (f.getMode().equals(FetchMode.JOIN)) {
						applyFetch(root, f.getAssociation().split("\\."), 0);
						setCriteria = true;
					}
				}
			}
		}
		if (setCriteria) {
			criteria.distinct(true);
		}
		return setCriteria;
	}

	private void applyFetch(final FetchParent<?, ?> parent, final String[] associations, final int index) {
		var fetch = parent.fetch(associations[index], JoinType.LEFT);
		if (index + 1 < associations.length) {
			applyFetch(fetch, associations, index + 1);
		}
	}

	/**
	 *
	 * @param t
	 *            Set a the fetched object
	 * @param fetch
	 *            Set the name of the fetch profile
	 */
	protected void enableProfilePostQuery(final T t, final String fetch) {
		if (fetch != null && t != null) {
			Fetch[] fetchDefs = getProfile(fetch);
			if(fetchDefs == null || fetchDefs.length < 1) {
				return;
			}
			for (Fetch f : fetchDefs) {
				if (f.getMode().equals(FetchMode.SELECT)) {
					String association = f.getAssociation();
					logger.debug("Setting fetch mode to SELECT for {}", association);
					if (association.indexOf(".") == -1) {
						initializeProperty(t, f.getAssociation());
					} else {
						List<String> associations = Arrays.asList(association.split("\\."));
						initializeProperties(t, associations);
					}
				}
			}
		}
	}

	/**
	 *
	 * @param o the object being initialized
	 * @param associations a list of associations being initialized
	 */
	protected void initializeProperties(final Object o, final List<String> associations) {
		var assocs = new ArrayList<String>(associations);
		String association = assocs.remove(0);
		Object associatedObject = initializeProperty(o, association);
		if (associatedObject == null) {
			return;
		} else if (Collection.class.isAssignableFrom(associatedObject.getClass())) {
			for (Object obj : (Collection) associatedObject) {
				if (!assocs.isEmpty()) {
					initializeProperties(obj, assocs);
				}
			}
		} else if (Map.class.isAssignableFrom(associatedObject.getClass())) {
			for (Object obj : ((Map) associatedObject).values()) {
				if (!assocs.isEmpty()) {
					initializeProperties(obj, assocs);
				}
			}
		} else {
			if (!assocs.isEmpty()) {
				initializeProperties(associatedObject, assocs);
			}
		}
	}

	/**
	 *
	 * @param o Set the object
	 * @param association Set the association to initialize
	 */
	protected Object initializeProperty(final Object o, final String association) {
		Object object;
		try {
			object = PropertyUtils.getProperty(o, association);
		} catch (Exception e) {
			logger.debug("Cannot get proxy " + association + " for class " + o.getClass());
			return null;
		}
		if (object == null) {
			return null;
		} else if (object instanceof HibernateProxy) {
			logger.trace("Initializing {}.{}", object.getClass().getName(), association);
			((HibernateProxy) object).getHibernateLazyInitializer().initialize();
			LazyInitializer lazyInitializer = ((HibernateProxy) object).getHibernateLazyInitializer();
			return lazyInitializer.getImplementation();
		} else if (object instanceof PersistentCollection) {
			((PersistentCollection) object).forceInitialization();
			return object;
		} else {
			return object;
		}
	}

	protected Class<T> type;

	public DaoImpl(final Class<T> newType, final SessionFactory sessionFactory) {
		this.type = newType;
		this.sessionFactory = sessionFactory;
	}

	protected Session getSession() {
		return sessionFactory.getCurrentSession();
	}

	/**
	 * @param identifier
	 *            Set the identifier
	 */
	public final void deleteById(final Long id) {
		var t = (T) getSession().getReference(type, id);
		getSession().remove(t);
	}

	/**
	 * @param identifier
	 *            Set the identifier
	 */
	public final void delete(final String identifier) {
		T t = load(identifier);
		getSession().remove(t);
	}

	/**
	 * @param id the primary key
	 * @return the loaded object
	 */
	public final T load(final Long id) {
		return load(id, null);
	}

	/**
	 * @param identifier
	 *            set the identifier
	 * @return the loaded object
	 */
	public final T load(final String identifier) {
		return load(identifier, null);
	}

	/**
	 * @param id
	 *            Set the primary key
	 * @return the object, or null if the object cannot be found
	 */
	public final T find(final Long id) {
		return find(id, null);
	}

	/**
	 * @param identifier
	 *            Set the identifier
	 * @return the object, or null if the object cannot be found
	 */
	public final T find(final String identifier) {
		return find(identifier, null);
	}

	/**
	 * @param id
	 *            Set the id
	 * @param fetch
	 *            Set the fetch profile (can be null)
	 * @return the loaded object
	 */
	public T load(final Long id, final String fetch) {
		var t = find(id, fetch);
		if (t == null) {
			throw new NotFoundException(type, id);
		}
		return t;
	}

	/**
	 * @param identifier
	 *            Set the identifier
	 * @param fetch
	 *            Set the fetch profile (can be null)
	 * @return the loaded object
	 */
	public T load(final String identifier, final String fetch) {
		var t = find(identifier, fetch);
		if (t == null) {
			throw new NotFoundException(type, identifier);
		}
		return t;
	}

	/**
	 * @param identifier
	 *            Set the identifer
	 * @param fetch
	 *            Set the fetch profile
	 * @return the object or null if it cannot be found
	 */
	public T find(final String identifier, final String fetch) {
		return uniqueResult("identifier", identifier, fetch);
	}

	/**
	 * @param id
	 *            Set the id
	 * @param fetch
	 *            Set the fetch profile
	 * @return the object or null if it cannot be found
	 */
	public T find(final Long id, final String fetch) {
		return uniqueResult("id", id, fetch);
	}

	protected T findOneByProperty(final String property, final Object value) {
		return uniqueResult(property, value, null);
	}

	private T uniqueResult(final String property, final Object value, final String fetch) {
		var builder = getSession().getCriteriaBuilder();
		var criteria = builder.createQuery(type);
		var root = criteria.from(type);
		criteria.select(root);
		criteria.where(builder.equal(root.get(property), value));
		enableProfilePreQuery(root, criteria, fetch);
		var results = getSession().createQuery(criteria).setMaxResults(2).getResultList();
		if (results.size() > 1) {
			throw new NonUniqueResultException();
		}
		var t = results.isEmpty() ? null : results.get(0);
		enableProfilePostQuery(t, fetch);
		return t;
	}

	/**
	 *
	 * @param t
	 *            The object to save.
	 * @return the saved object
	 */
	public final T save(final T t) {
		getSession().persist(t);
		return t;
	}

	/**
	 *
	 * @param t
	 *            The object to save.
	 */
	public final void saveOrUpdate(final T t) {
		if (t.getId() == null) {
			getSession().persist(t);
		} else {
			getSession().merge(t);
		}
	}

	/**
	 *
	 * @param t
	 *            The object to update.
	 */
	public final void update(final T t) {
		getSession().merge(t);
	}

	/**
	 *
	 * @param t
	 *            The object to merge.
	 * @return the merged object
	 */
	public final T merge(final T t) {
		return (T) getSession().merge(t);
	}

	/**
	 * @return the total number of objects
	 */
	public final Long count() {
		CriteriaBuilder builder = getSession().getCriteriaBuilder();
		CriteriaQuery<Long> criteria = builder.createQuery(Long.class);
		criteria.select(builder.count(criteria.from(type)));

		return getSession().createQuery(criteria).getSingleResult();
	}

	/**
	 * @param page Set the offset (in size chunks, 0-based), optional
	 * @param size Set the page size
	 * @return A list of results
	 */
	public final List<T> list(final Integer page, final Integer size) {
		CriteriaQuery<T> criteria = getSession().getCriteriaBuilder().createQuery(type);
		criteria.select(criteria.from(type));

		TypedQuery<T> query = getSession().createQuery(criteria);
		if (size != null) {
			query.setMaxResults(size);
			if (page != null) {
				query.setFirstResult(page * size);
			}
		}

		return query.getResultList();
	}

	public final List<T> list() {
		return list(null, null);
	}

	public void refresh(T t) {
		getSession().refresh(t);
	}
}