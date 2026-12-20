package org.powo.harvest.common;

import org.springframework.batch.item.Chunk;
import org.springframework.batch.item.ItemWriter;
import org.springframework.orm.hibernate5.HibernateCallback;
import org.springframework.orm.hibernate5.support.HibernateDaoSupport;

public class HibernateSessionItemWriter<T> extends HibernateDaoSupport implements ItemWriter<T> {

	private boolean clearSession = true;

	public void setClearSession(boolean clearSession) {
		this.clearSession = clearSession;
	}

	@Override
	public void write(Chunk<? extends T> chunk) {
		var template = getHibernateTemplate();
		if (template == null) {
			throw new IllegalStateException("No HibernateTemplate configured");
		}
		template.execute((HibernateCallback<Void>) session -> {
			for (T item : chunk.getItems()) {
				if (session.contains(item)) {
					session.update(item);
				} else {
					session.saveOrUpdate(item);
				}
			}
			session.flush();
			if (clearSession) {
				session.clear();
			}
			return null;
		});
	}
}
