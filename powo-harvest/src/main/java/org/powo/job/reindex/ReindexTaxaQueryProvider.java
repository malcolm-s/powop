package org.powo.job.reindex;

import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;

import org.hibernate.FlushMode;
import org.hibernate.Session;
import org.springframework.batch.core.configuration.annotation.StepScope;
import org.springframework.batch.infrastructure.item.database.orm.JpaQueryProvider;
import org.springframework.stereotype.Component;

@Component
@StepScope
public class ReindexTaxaQueryProvider implements JpaQueryProvider {

	private EntityManager entityManager;

	@Override
	public Query createQuery() {
		return entityManager.createQuery("select t from Taxon t join fetch t.authority");
	}

	@Override
	public void setEntityManager(EntityManager entityManager) {
		this.entityManager = entityManager;

		// Lazy-loaded entities also need read-only mode and manual flush.
		// This step does not write to the database.
		var session = entityManager.unwrap(Session.class);
		session.setDefaultReadOnly(true);
		session.setHibernateFlushMode(FlushMode.MANUAL);
	}
}
