package org.powo.persistence.solr;

import org.apache.solr.client.solrj.SolrQuery;
import org.powo.pager.Page;

public class PageNumberQuery extends BaseQueryOption {

	@Override
	public void addQueryOption(String key, String value, SolrQuery query) {
		var rows = query.getRows() == null ? Page.DEFAULT_PAGE_SIZE : query.getRows();
		var start = Integer.parseInt(value) * rows;

		query.setStart(start);
	}
}
