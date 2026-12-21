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
package org.powo.harvest.common;


import jakarta.persistence.NoResultException;

import org.hibernate.SessionFactory;
import org.hibernate.query.Query;
import org.springframework.batch.core.ExitStatus;
import org.springframework.batch.core.StepContribution;
import org.springframework.batch.core.scope.context.ChunkContext;
import org.springframework.batch.core.step.tasklet.Tasklet;
import org.springframework.batch.repeat.RepeatStatus;
import org.springframework.transaction.annotation.Transactional;

public class SingleRecordQueryTasklet implements Tasklet {

	private SessionFactory sessionFactory;
	private String queryString;

	public void setSessionFactory(SessionFactory sessionFactory) {
		this.sessionFactory = sessionFactory;
	}

	public SessionFactory getSessionFactory() {
		return sessionFactory;
	}

	/**
	 * @param queryString Set the query string
	 */
	public void setQueryString(final String queryString) {
		this.queryString = queryString;
	}

	@Override
	@Transactional
	public RepeatStatus execute(StepContribution contribution, ChunkContext chunkContext) throws Exception {
		if (sessionFactory == null) {
			throw new IllegalStateException("No SessionFactory configured");
		}
		Query<String> query = sessionFactory.getCurrentSession().createQuery(queryString, String.class);
		query.setMaxResults(1);
		query.setFirstResult(0);

		try {
			String result = query.getSingleResult();
			chunkContext.getStepContext().getStepExecution().getJobExecution()
					.getExecutionContext().put("record.identifier", result);
			contribution.setExitStatus(new ExitStatus("MORE_RESULTS"));
		} catch (NoResultException e) {
			contribution.setExitStatus(new ExitStatus("NO_MORE_RESULTS"));
		}

		return RepeatStatus.FINISHED;
	}
}
