package org.powo.job.delete;

import java.io.IOException;
import java.util.List;

import org.apache.solr.client.solrj.SolrClient;
import org.apache.solr.client.solrj.SolrServerException;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.query.Query;
import org.powo.model.Taxon;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class GenericHibernateDeleter<T>{
	
	private static Logger logger = LoggerFactory.getLogger(GenericHibernateDeleter.class);
	
	public void unlinkTaxon(Long id, Session session){
		
		
		
		Query acceptednameQuery = session.createQuery("update Taxon set acceptedNameUsage = null where acceptedNameUsage_id =:id");
		acceptednameQuery.setParameter("id", id);
		acceptednameQuery.executeUpdate();
		
		Query originalnameQuery = session.createQuery("update Taxon set originalNameUsage = null where originalNameUsage_id =:id");
		originalnameQuery.setParameter("id", id);
		originalnameQuery.executeUpdate();
		
	}
	
	public void delete(SessionFactory sessionFactory, Class<T> clazz, String resource_id, String type, SolrClient solrClient){
		int listsize = 5000;
		while(listsize > 0){
			Session session = sessionFactory.openSession();
			org.hibernate.Transaction tx = session.beginTransaction();
			var query = session.createNativeQuery("select " + "id from " + type + " where resource_id = " + resource_id);
			@SuppressWarnings("unchecked")
			var list = (List<Number>) query.getResultList();
			listsize = list.size();
			logger.debug("there are " + listsize + " items found for delete in " + type);
			for (var item : list) {
				
				if(clazz == Taxon.class){
					logger.trace("unlinking taxa");
					 unlinkTaxon(item.longValue(), session);
				}
				
				try {
					solrClient.deleteById(type + "_" + item.toString() );
					solrClient.commit(true,true);
				} catch (SolrServerException | IOException e) {
					logger.debug(e.getMessage());		
				}
				
				session.remove(session.getReference(clazz, item.longValue()));
				
			}
			session.flush();
			session.clear();
			tx.commit();
			session.close();
		}
		if(sessionFactory.getCache() != null){
        sessionFactory.getCache().evictEntityData();
		}
		if(sessionFactory.getCache() != null){
			sessionFactory.getCache().evictCollectionData();
			}
		if(sessionFactory.getCache() != null){
			sessionFactory.getCache().evictDefaultQueryRegion();
			}
		
        
        

	}
}
