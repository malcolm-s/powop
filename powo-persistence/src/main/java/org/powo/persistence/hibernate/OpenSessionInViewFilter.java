package org.powo.persistence.hibernate;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;

import org.hibernate.FlushMode;
import org.hibernate.Session;
import org.springframework.orm.jpa.support.OpenEntityManagerInViewFilter;

/**
 * Opens a Hibernate Session for the duration of a web request.
 *
 * Spring Framework 7 removed the Hibernate-specific OpenSessionInViewFilter.
 * This class uses the JPA filter with the Hibernate SessionFactory and
 * keeps the previous manual flush mode.
 */
public class OpenSessionInViewFilter extends OpenEntityManagerInViewFilter {

	@Override
	protected EntityManager createEntityManager(EntityManagerFactory emf) {
		var entityManager = super.createEntityManager(emf);
		entityManager.unwrap(Session.class).setHibernateFlushMode(FlushMode.MANUAL);
		return entityManager;
	}
}
