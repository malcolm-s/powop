package org.powo.job.reindex;

import org.springframework.batch.core.configuration.annotation.StepScope;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;

import org.hibernate.FlushMode;
import org.hibernate.Session;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.batch.infrastructure.item.database.orm.JpaQueryProvider;
import org.springframework.stereotype.Component;

@Component
@StepScope
public class ReindexTaxaQueryProvider implements JpaQueryProvider {
  private Logger log = LoggerFactory.getLogger(ReindexTaxaQueryProvider.class);
  private EntityManager entityManager;

  @Override
  public Query createQuery() {
    return entityManager.createQuery("from Taxon t join fetch t.authority");
  }

  @Override
  public void setEntityManager(EntityManager entityManager) {
    this.entityManager = entityManager;

    // We set the default behaviour to be read only here because setting it as a query hint only to entities in that query.
    // There are entities which are loaded lazily as part of reindexing which we also want to be read only. We can also set
		// the FlushMode to manual since we do not write anything to the database in this step.
    var session = entityManager.unwrap(Session.class);
    session.setDefaultReadOnly(true);
		session.setHibernateFlushMode(FlushMode.MANUAL);
  }
}
