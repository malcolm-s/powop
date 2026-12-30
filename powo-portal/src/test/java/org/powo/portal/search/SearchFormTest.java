package org.powo.portal.search;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;

import org.junit.jupiter.api.Test;

class SearchFormTest {

	@Test
	void readsSearchValuesFromRequestParams() {
		var form = new SearchForm(Map.of(
				"q", " passion ",
				"family", "Passifloraceae",
				"location", "Colombia"));

		assertEquals("passion", form.q());
		assertEquals("Passifloraceae", form.value(SearchField.FAMILY));
		assertEquals("Colombia", form.value(SearchField.LOCATION));
		assertTrue(form.hasAdvanced());
	}

	@Test
	void emptyFormHasNoAdvancedValues() {
		var form = SearchForm.empty();

		assertEquals("", form.q());
		assertFalse(form.hasAdvanced());
		assertEquals(SearchField.values().length, form.advancedFields().size());
	}
}
