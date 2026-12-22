package org.powo.persistence.solr;

import org.apache.solr.client.solrj.SolrQuery;

public class PageSizeQuery extends BaseQueryOption {

	@Override
	public void addQueryOption(String key, String value, SolrQuery query) {
		Integer currentRows = query.getRows();
		Integer pageSize = Integer.valueOf(value);
		query.setRows(pageSize);
		if(query.getStart() != null && currentRows != null){
			var page = query.getStart() / currentRows;
			query.setStart(page * pageSize);
		}
	}
}
