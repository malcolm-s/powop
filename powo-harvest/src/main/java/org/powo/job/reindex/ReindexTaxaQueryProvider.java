package org.powo.job.reindex;

import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;

import org.springframework.batch.core.configuration.annotation.StepScope;
import org.springframework.batch.infrastructure.item.database.orm.JpaQueryProvider;
import org.springframework.stereotype.Component;

@Component
@StepScope
public class ReindexTaxaQueryProvider implements JpaQueryProvider {

	private EntityManager entityManager;

	@Override
	public Query createQuery() {
		var query = entityManager.createQuery("select t from Taxon t join fetch t.authority");
		query.setHint("org.hibernate.readOnly", true);
		query.setHint("org.hibernate.flushMode", "MANUAL");
		return query;
	}

	@Override
	public void setEntityManager(EntityManager entityManager) {
		this.entityManager = entityManager;
	}
}
