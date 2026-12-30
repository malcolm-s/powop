package org.powo.portal.json;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * One search suggestion, shaped for the autocomplete dropdown.
 */
public record Suggestion(String value, String display, String category) {

	private static final List<String> SUGGESTER_ORDER = List.of(
			"common-name", "scientific-name", "location", "characteristic");
	private static final Set<String> PREFIXED_SUGGESTERS = Set.of("location", "characteristic");
	private static final int LIMIT_PER_CATEGORY = 5;

	public static List<Suggestion> from(Map<String, List<String>> suggestedTerms) {
		var suggestions = new ArrayList<Suggestion>();
		if (suggestedTerms == null) {
			return suggestions;
		}
		for (var suggester : SUGGESTER_ORDER) {
			var terms = suggestedTerms.get(suggester);
			if (terms == null) {
				continue;
			}
			for (var term : terms.stream().limit(LIMIT_PER_CATEGORY).toList()) {
				var value = PREFIXED_SUGGESTERS.contains(suggester) ? suggester + ":" + term : term;
				suggestions.add(new Suggestion(value, term, suggester.replace('-', ' ')));
			}
		}
		return suggestions;
	}
}
