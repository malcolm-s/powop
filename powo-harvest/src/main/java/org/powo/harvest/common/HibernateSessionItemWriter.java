package org.powo.harvest.common;

import org.hibernate.SessionFactory;
import org.springframework.batch.infrastructure.item.Chunk;
import org.springframework.batch.infrastructure.item.ItemWriter;

public class HibernateSessionItemWriter<T> implements ItemWriter<T> {

	private SessionFactory sessionFactory;
	private boolean clearSession = true;

	public void setSessionFactory(SessionFactory sessionFactory) {
		this.sessionFactory = sessionFactory;
	}

	public void setClearSession(boolean clearSession) {
		this.clearSession = clearSession;
	}

	@Override
	public void write(Chunk<? extends T> chunk) {
		if (sessionFactory == null) {
			throw new IllegalStateException("No SessionFactory configured");
		}
		var session = sessionFactory.getCurrentSession();
		for (T item : chunk.getItems()) {
			session.merge(item);
		}
		session.flush();
		if (clearSession) {
			session.clear();
		}
	}
}
