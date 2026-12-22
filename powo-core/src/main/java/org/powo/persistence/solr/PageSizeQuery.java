package org.powo.persistence.solr;

import org.apache.solr.client.solrj.SolrQuery;
import org.powo.pager.Page;

public class PageSizeQuery extends BaseQueryOption {

	@Override
	public void addQueryOption(String key, String value, SolrQuery query) {
		var currentRows = query.getRows();
		var pageSize = Integer.valueOf(value);
		query.setRows(pageSize);
		if (query.getStart() != null) {
			var previousRows = currentRows == null ? Page.DEFAULT_PAGE_SIZE : currentRows;
			var page = query.getStart() / previousRows;
			query.setStart(page * pageSize);
		}
	}
}
