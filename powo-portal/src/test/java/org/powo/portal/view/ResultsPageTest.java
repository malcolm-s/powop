package org.powo.portal.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.LinkedHashMap;

import org.junit.jupiter.api.Test;
import org.powo.portal.json.SearchResponse;

public class ResultsPageTest {

	private ResultsPage page() {
		var response = SearchResponse.builder()
				.totalResults(100)
				.page(1)
				.totalPages(5)
				.perPage(24)
				.cursor("next-cursor")
				.build();
		var params = new LinkedHashMap<String, String>();
		params.put("q", "family:Asteraceae");
		params.put("f", "accepted_names");
		params.put("sort", "name_asc");
		params.put("layout", "list");
		params.put("page.size", "120");
		params.put("p", "1");
		params.put("cursor", "abc");
		params.put("format", "json");
		return new ResultsPage(response, "accepted_names", "name_asc", "list", params);
	}

	@Test
	public void filterUrlTogglesFacetsAndResetsPaging() {
		var page = page();

		assertEquals(
				"/results?q=family%3AAsteraceae&f=accepted_names%2Chas_images&sort=name_asc&layout=list&page.size=120",
				page.filterUrl("has_images"));
		assertEquals(
				"/results?q=family%3AAsteraceae&sort=name_asc&layout=list&page.size=120",
				page.filterUrl("accepted_names"));
	}

	@Test
	public void sortUrlSetsSortAndResetsPaging() {
		var page = page();

		assertEquals(
				"/results?q=family%3AAsteraceae&f=accepted_names&sort=name_desc&layout=list&page.size=120",
				page.sortUrl("name_desc"));
		assertTrue(page.sortUrl("relevance").contains("q=family%3AAsteraceae"));
		assertFalse(page.sortUrl("relevance").contains("sort="));
		assertFalse(page.sortUrl("relevance").contains("p="));
		assertFalse(page.sortUrl("relevance").contains("cursor="));
	}

	@Test
	public void layoutUrlChangesOnlyLayout() {
		var page = page();

		assertTrue(page.layoutUrl("grid").contains("layout=grid"));
		assertTrue(page.layoutUrl("grid").contains("p=1"));
		assertTrue(page.layoutUrl("grid").contains("cursor=abc"));
	}

	@Test
	public void queryParamsExcludePagingAndFormat() {
		var params = page().queryParams();

		assertEquals("family:Asteraceae", params.get("q"));
		assertEquals("accepted_names", params.get("f"));
		assertEquals("name_asc", params.get("sort"));
		assertEquals("list", params.get("layout"));
		assertFalse(params.containsKey("page.size"));
		assertFalse(params.containsKey("p"));
		assertFalse(params.containsKey("cursor"));
		assertFalse(params.containsKey("format"));
	}

	@Test
	public void firstAndNextPageUrlsKeepFilters() {
		var page = page();

		assertTrue(page.firstPageUrl().contains("f=accepted_names"));
		assertTrue(page.firstPageUrl().contains("layout=list"));
		assertTrue(page.firstPageUrl().contains("cursor=*"));
		assertTrue(page.firstPageUrl().contains("p=0"));
		assertTrue(page.nextPageUrl().contains("cursor=next-cursor"));
		assertTrue(page.nextPageUrl().contains("p=1"));
	}
}
