package org.powo.portal.json;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

public class SuggestionTest {

	@Test
	public void shapesSuggestionsInCategoryOrderWithPrefixesAndLimit() {
		var terms = new LinkedHashMap<String, List<String>>();
		terms.put("location", List.of("Africa", "Asia", "Europe", "America", "Oceania", "Antarctica"));
		terms.put("characteristic", List.of("woody"));
		terms.put("common-name", List.of("Rose"));
		terms.put("scientific-name", List.of("Rosa"));
		terms.put("other", List.of("ignored"));

		var suggestions = Suggestion.from(terms);

		assertEquals(8, suggestions.size());
		assertEquals(new Suggestion("Rose", "Rose", "common name"), suggestions.get(0));
		assertEquals(new Suggestion("Rosa", "Rosa", "scientific name"), suggestions.get(1));
		assertEquals(new Suggestion("location:Africa", "Africa", "location"), suggestions.get(2));
		assertEquals(new Suggestion("location:Oceania", "Oceania", "location"), suggestions.get(6));
		assertEquals(new Suggestion("characteristic:woody", "woody", "characteristic"), suggestions.get(7));
	}

	@Test
	public void handlesMissingOrEmptySuggestions() {
		assertTrue(Suggestion.from(null).isEmpty());
		assertTrue(Suggestion.from(Map.of()).isEmpty());
	}
}
