package org.powo.portal.view;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.powo.portal.json.SearchResponse;
import org.powo.portal.json.SearchResult;

/**
 * View data for the server-rendered search results page.
 */
public record ResultsPage(
		SearchResponse response,
		String filters,
		String sort,
		String layout,
		Map<String, String> params) {

	private static final Map<String, String> SORT_DESCRIPTIONS = Map.of(
			"relevance", "by relevance",
			"name_asc", "alphabetically ascending",
			"name_desc", "alphabetically descending");

	private static final Map<String, String> FILTER_DESCRIPTIONS = Map.of(
			"accepted_names", "accepted names only",
			"has_images", "has images",
			"family_f", "families",
			"genus_f", "genera",
			"species_f", "species",
			"infraspecific_f", "infraspecifics");

	private static final Set<String> FORM_EXCLUDED_PARAMS = Set.of("cursor", "p", "format", "page.size");

	public ResultsPage {
		params = params == null ? Map.of() : new LinkedHashMap<>(params);
	}

	public List<String> selectedFilters() {
		if (filters == null || filters.isBlank()) {
			return List.of();
		}
		return Arrays.stream(filters.split(","))
				.map(String::trim)
				.filter(value -> !value.isEmpty())
				.toList();
	}

	public boolean hasFilter(String facet) {
		return selectedFilters().contains(facet);
	}

	public String sortDescription() {
		return SORT_DESCRIPTIONS.getOrDefault(sort, SORT_DESCRIPTIONS.get("relevance"));
	}

	public List<String> filterDescriptions() {
		return selectedFilters().stream()
				.filter(FILTER_DESCRIPTIONS::containsKey)
				.map(FILTER_DESCRIPTIONS::get)
				.toList();
	}

	public boolean isSort(String value) {
		return sort != null && sort.equals(value);
	}

	public boolean isLayout(String value) {
		return layout != null && layout.equals(value);
	}

	public String filterUrl(String facet) {
		var selected = new LinkedHashSet<>(selectedFilters());
		if (!selected.remove(facet)) {
			selected.add(facet);
		}
		var next = new LinkedHashMap<>(params);
		next.remove("cursor");
		next.remove("p");
		if (selected.isEmpty()) {
			next.remove("f");
		} else {
			next.put("f", String.join(",", selected));
		}
		return url(next);
	}

	public String sortUrl(String value) {
		var next = new LinkedHashMap<>(params);
		next.remove("cursor");
		next.remove("p");
		if ("relevance".equals(value)) {
			next.remove("sort");
		} else {
			next.put("sort", value);
		}
		return url(next);
	}

	public String layoutUrl(String value) {
		var next = new LinkedHashMap<>(params);
		next.put("layout", value);
		return url(next);
	}

	public Map<String, String> queryParams() {
		var result = new LinkedHashMap<String, String>();
		params.forEach((key, value) -> {
			if (!FORM_EXCLUDED_PARAMS.contains(key) && value != null && !value.isEmpty()) {
				result.put(key, value);
			}
		});
		return result;
	}

	public String firstPageUrl() {
		return pageUrl("*", 0);
	}

	public String nextPageUrl() {
		if (!hasNextPage()) {
			return null;
		}
		return pageUrl(response.getCursor(), response.getPage());
	}

	private String pageUrl(String cursor, int page) {
		var next = new LinkedHashMap<>(params);
		next.remove("cursor");
		next.remove("p");
		next.remove("format");
		next.put("cursor", cursor);
		next.put("p", String.valueOf(page));
		return url(next);
	}

	private static String url(Map<String, String> values) {
		var query = values.entrySet().stream()
				.filter(entry -> !"format".equals(entry.getKey()))
				.filter(entry -> entry.getValue() != null && !entry.getValue().isEmpty())
				.map(entry -> encode(entry.getKey()) + "=" + encode(entry.getValue()))
				.collect(Collectors.joining("&"));
		return query.isEmpty() ? "/results" : "/results?" + query;
	}

	private static String encode(String value) {
		return URLEncoder.encode(value, StandardCharsets.UTF_8);
	}

	public boolean hasResults() {
		return totalResults() > 0;
	}

	public boolean hasPagination() {
		return response.getTotalPages() != null && response.getTotalPages() > 1;
	}

	public boolean hasNextPage() {
		return hasPagination() && response.getPage() != null && response.getPage() < response.getTotalPages();
	}

	public boolean showFooter() {
		return hasPagination() || totalResults() > 24;
	}

	public boolean showPageSize() {
		return totalResults() > 24;
	}

	public boolean isPerPage(int value) {
		return response.getPerPage() != null && response.getPerPage() == value;
	}

	public String colorTheme(SearchResult result) {
		if (!result.isAccepted()) {
			return "s-theme-Synonym";
		}
		var rank = result.getRank() == null ? "" : result.getRank().toLowerCase();
		return switch (rank) {
			case "family", "genus", "species" -> "s-theme-" + result.getRank();
			case "subspecies", "infraspecificname", "infrasubspecificname", "variety", "subvariety", "form",
					"subform", "" -> "s-theme-Infraspecific";
			default -> "";
		};
	}

	private int totalResults() {
		return response.getTotalResults() == null ? 0 : response.getTotalResults();
	}
}
