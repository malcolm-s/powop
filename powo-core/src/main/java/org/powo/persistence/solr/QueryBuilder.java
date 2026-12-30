package org.powo.persistence.solr;

import java.util.Map;

import org.apache.solr.client.solrj.SolrQuery;
import org.powo.model.solr.DefaultQueryOption;
import org.powo.model.solr.QueryOption;
import org.powo.model.solr.SolrFieldNameMappings;
import org.powo.model.solr.SolrFields;
import com.google.common.collect.BiMap;
import com.google.common.collect.ImmutableMap;

public class QueryBuilder {

	private SolrQuery query = new SolrQuery().setRequestHandler("/powop_search");
	private static final BiMap<String, String> fieldNames = SolrFieldNameMappings.map;

	private static final Map<String, QueryOption> queryMappings = new ImmutableMap.Builder<String, QueryOption>()
			.put("any", new MultiFieldQuery(SolrFields.MAIN))
			.put("base.class_searchable_b", new SearchableFilterQuery())
			.put("cursor", new CursorQuery())
			.put("f", new ResultsFilterQuery())
			.put("names", new MultiFieldQuery(SolrFields.ALL_NAMES))
			.put("page", new PageNumberQuery())
			.put("page.size", new PageSizeQuery())
			.put("perPage", new PageSizeQuery())
			.put("sort", new SortQuery())
			.put("taxon.description_t", new MultiFieldQuery(SolrFields.CHARACTERISTICS))
			.put("taxon.name_published_in_year_i", new RangeFilterQuery())
			.build();

	private static final QueryOption basicMapper = new SingleFieldFilterQuery();

	public QueryBuilder(){
		query = new SolrQuery().setRequestHandler("/powop_search");
	}

	public QueryBuilder(DefaultQueryOption defaultQuery, Map<String, String> params){
		this();
		defaultQuery.add(query);

		// Default to cursor start
		addParam("cursor", "*");

		for(var entry : params.entrySet()){
			addParam(entry.getKey(), entry.getValue());
		}
	}

	public QueryBuilder addParam(String key, String value) {
		if(key.equals("format")) {
			return this;
		}
		if(key.equals("q")) {
			parseQuery(value);
		} else {
			mapParams(key, value);
		}

		return this;
	}

	/* The main query can be a compound query such as q=africa,leaf:compound
	 * It is a comma delimited list of either a single search term or key:value term
	 * terms without a key are treated as if they had key = any */
	private void parseQuery(String q) {
		for(var term : q.split("\\s*,\\s*")) {
			var terms = term.split("\\s*:\\s*");
			String key, value;
			if(terms.length == 2) {
				key = terms[0];
				value = terms[1];
			} else {
				key = "any";
				value = terms[0];
			}

			mapParams(key, value);
		}
	}

	private void mapParams(String key, String value) {
		var mappedKey = fieldNames.get(key.toLowerCase());
		if(mappedKey != null){
			key = mappedKey;
		}

		var queryOption = queryMappings.get(key);
		if(queryOption != null) {
			queryOption.addQueryOption(key, value, query);
		} else {
			basicMapper.addQueryOption(key, value, query);
		}
	}

	public QueryBuilder addHighlightField(String field) {
		query.addHighlightField(field);
		return this;
	}

	public SolrQuery build () {
		return query;
	}
}
