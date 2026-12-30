package org.powo.portal.search;

/**
 * One escaped Solr field expression, such as {@code taxon.family_s_lower:"Poaceae"}.
 */
public record SolrClause(String field, String expression) {
}
