package org.powo.portal.view;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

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
		String firstPageUrl,
		String nextPageUrl) {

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
