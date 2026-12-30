package org.powo.portal.search;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.powo.model.solr.DefaultQueryOption;

import gg.jte.ContentType;
import gg.jte.TemplateEngine;

class SearchQueryBuilderTest {

	private static final TemplateEngine TEMPLATES = TemplateEngine.createPrecompiled(ContentType.Html);
	private static final DefaultQueryOption DEFAULT_QUERY = query ->
			query.addFilterQuery("taxon.kingdom_s_lower:Plantae");

	private org.apache.solr.client.solrj.SolrQuery build(Map<String, String> params) {
		return new SearchQueryBuilder(TEMPLATES).build(DEFAULT_QUERY, params);
	}

	@Test
	void buildsEmptyQueryForEmptyParams() {
		var query = build(Map.of());

		assertEquals("*:*", query.getQuery());
		assertTrue(Arrays.asList(query.getFilterQueries()).contains("taxon.kingdom_s_lower:Plantae"));
		assertEquals("*", query.getParams("cursorMark")[0]);
		assertNull(query.getRows());
		assertNull(query.getStart());
	}

	@Test
	void searchTermCoversMainFieldsWithExactAndTextForms() {
		var query = build(Map.of("q", "Aster"));

		assertTrue(query.getQuery().contains("taxon.scientific_name_s_lower:\"Aster\""));
		assertTrue(query.getQuery().contains("taxon.vernacular_names_t:\"Aster\"~10"));
		assertTrue(query.getQuery().contains("taxon.description_general_t:\"Aster\"~10"));
		assertTrue(query.getQuery().contains(" OR "));
	}

	@Test
	void separatesFormFieldsAndCombinesThemWithAnd() {
		var query = build(Map.of(
				"family", "Asteraceae",
				"name", "Aster alpinum",
				"location", "Southern South America"));

		assertTrue(query.getQuery().contains("taxon.family_s_lower:\"Asteraceae\""));
		assertTrue(query.getQuery().contains("taxon.scientific_name_s_lower:\"Aster alpinum\""));
		assertTrue(query.getQuery().contains("taxon.distribution_ss_lower:\"Southern South America\""));
		assertEquals(2, query.getQuery().split(" AND ").length - 1);
	}

	@Test
	void escapesQuotesAndBackslashesInValues() {
		var query = build(Map.of("family", "Aster \"alpinum\" \\"));

		assertTrue(query.getQuery().contains("taxon.family_s_lower:\"Aster \\\"alpinum\\\" \\\\\""));
	}

	@Test
	void characteristicSearchesAllCharacteristicFields() {
		var query = build(Map.of("characteristic", "woody"));

		assertTrue(query.getQuery().contains("taxon.description_appearance_t:\"woody\"~10"));
		assertTrue(query.getQuery().contains("taxon.description_flower_t:\"woody\"~10"));
		assertTrue(query.getQuery().contains("taxon.description_vegitativePropagation_t:\"woody\"~10"));
	}

	@Test
	void appliesFiltersSortCursorAndPaging() {
		var query = build(Map.of(
				"q", "Aster",
				"f", "has_images",
				"sort", "name_asc",
				"cursor", "abc",
				"page.size", "120",
				"p", "1"));

		assertTrue(Arrays.asList(query.getFilterQueries()).contains("taxon.images_not_empty_b:true"));
		assertEquals("sortable asc,id asc", query.getParams("sort")[0]);
		assertEquals("abc", query.getParams("cursorMark")[0]);
		assertEquals(120, query.getRows());
		assertEquals(120, query.getStart());
	}

	@Test
	void pageWithoutPageSizeUsesDefaultRows() {
		var query = build(Map.of("p", "2"));

		assertNull(query.getRows());
		assertEquals(48, query.getStart());
	}

	@Test
	void ignoresInvalidPagingValues() {
		var query = build(Map.of("page.size", "many", "p", "first"));

		assertNull(query.getRows());
		assertNull(query.getStart());
	}
}
