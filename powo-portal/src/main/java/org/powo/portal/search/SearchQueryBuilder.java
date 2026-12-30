package org.powo.portal.search;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;

import org.apache.solr.client.solrj.SolrQuery;
import org.apache.solr.client.solrj.util.ClientUtils;
import org.apache.solr.common.params.CursorMarkParams;
import org.powo.model.solr.DefaultQueryOption;
import org.powo.model.solr.SolrFields;
import org.powo.pager.Page;
import org.powo.persistence.solr.ResultsFilterQuery;
import org.powo.persistence.solr.SortQuery;
import org.springframework.stereotype.Component;

import gg.jte.TemplateEngine;
import gg.jte.output.StringOutput;

/**
 * Builds search queries from the separate fields of the advanced search form.
 */
@Component
public class SearchQueryBuilder {

	private final TemplateEngine templates;

	public SearchQueryBuilder(TemplateEngine templates) {
		this.templates = templates;
	}

	public SolrQuery build(DefaultQueryOption defaultQuery, Map<String, String> params) {
		var query = new SolrQuery().setRequestHandler("/powop_search");
		defaultQuery.add(query);
		query.setQuery(queryString(params));
		applyCursor(query, params.get("cursor"));
		applyFilters(query, params.get("f"));
		applySort(query, params.get("sort"));
		applyPageSize(query, params.get("page.size"));
		applyPage(query, params.get("p"));
		return query;
	}

	private String queryString(Map<String, String> params) {
		var terms = new ArrayList<List<SolrClause>>();
		addTerm(terms, params.get(SearchForm.QUERY_PARAM), SolrFields.MAIN);
		for (var field : SearchField.values()) {
			addTerm(terms, params.get(field.param()), field.solrFields());
		}
		return render(terms);
	}

	private void addTerm(List<List<SolrClause>> terms, String value, Collection<String> fields) {
		if (value == null || value.isBlank()) {
			return;
		}
		var term = value.trim();
		terms.add(fields.stream()
				.map(field -> new SolrClause(field, clauseValue(field, term)))
				.toList());
	}

	/**
	 * Exact string fields match the whole value. Text fields match separate words with a small boost.
	 * Other fields use the standard Solr escaping rules.
	 */
	private String clauseValue(String field, String value) {
		if (field.endsWith("_t")) {
			return quoted(value) + "~10";
		}
		if (field.endsWith("_s") || field.endsWith("_s_lower") || field.endsWith("_ss_lower")) {
			return quoted(value);
		}
		return ClientUtils.escapeQueryChars(value).replace(" ", "+");
	}

	private String quoted(String value) {
		return "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"") + "\"";
	}

	private String render(List<List<SolrClause>> terms) {
		var renderedTerms = terms.stream().map(this::renderTerm).toList();
		return render("search/query", Map.of("terms", renderedTerms));
	}

	private String renderTerm(List<SolrClause> clauses) {
		var renderedClauses = clauses.stream().map(this::renderClause).toList();
		return render("search/term", Map.of("clauses", renderedClauses));
	}

	private String renderClause(SolrClause clause) {
		return render("search/clause", Map.of("clause", clause));
	}

	private String render(String template, Map<String, Object> params) {
		var output = new StringOutput();
		templates.render(template, params, output);
		return output.toString().trim();
	}

	private void applyCursor(SolrQuery query, String value) {
		var cursor = value == null || value.isBlank() || "*".equals(value.trim())
				? CursorMarkParams.CURSOR_MARK_START
				: value.trim();
		query.set(CursorMarkParams.CURSOR_MARK_PARAM, cursor);
	}

	private void applyFilters(SolrQuery query, String value) {
		if (value != null && !value.isBlank()) {
			new ResultsFilterQuery().addQueryOption("f", value.trim(), query);
		}
	}

	private void applySort(SolrQuery query, String value) {
		if (value != null && !value.isBlank()) {
			new SortQuery().addQueryOption("sort", value.trim(), query);
		}
	}

	private void applyPageSize(SolrQuery query, String value) {
		var size = parseNumber(value);
		if (size > 0) {
			query.setRows(size);
		}
	}

	private void applyPage(SolrQuery query, String value) {
		var page = parseNumber(value);
		if (page >= 0) {
			var rows = query.getRows() == null ? Page.DEFAULT_PAGE_SIZE : query.getRows();
			query.setStart(page * rows);
		}
	}

	private int parseNumber(String value) {
		try {
			return value == null ? -1 : Integer.parseInt(value.trim());
		} catch (NumberFormatException e) {
			return -1;
		}
	}
}
