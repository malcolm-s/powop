package org.powo.portal.search;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Values shown in the search box and the advanced search form.
 */
public final class SearchForm {

	public static final String QUERY_PARAM = "q";

	private final Map<String, String> values;

	public SearchForm(Map<String, String> params) {
		var formValues = new LinkedHashMap<String, String>();
		formValues.put(QUERY_PARAM, clean(params.get(QUERY_PARAM)));
		for (var field : SearchField.values()) {
			formValues.put(field.param(), clean(params.get(field.param())));
		}
		this.values = formValues;
	}

	public static SearchForm empty() {
		return new SearchForm(Map.of());
	}

	public String q() {
		return values.get(QUERY_PARAM);
	}

	public String value(SearchField field) {
		return values.get(field.param());
	}

	public List<AdvancedField> advancedFields() {
		return Arrays.stream(SearchField.values())
				.map(field -> new AdvancedField(field.param(), field.label(), value(field)))
				.toList();
	}

	public boolean hasAdvanced() {
		return Arrays.stream(SearchField.values()).anyMatch(field -> !value(field).isBlank());
	}

	private static String clean(String value) {
		return value == null ? "" : value.trim();
	}

	public record AdvancedField(String param, String label, String value) {
	}
}
