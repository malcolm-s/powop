package org.powo.persistence.solr;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.core.StringContains.containsString;

import java.util.Arrays;
import org.junit.jupiter.api.Test;
import org.powo.persistence.solr.AutoCompleteBuilder;

public class AutoCompleteBuilderTest {

	@Test
	public void testWorkingSuggesters() {
		var query = new AutoCompleteBuilder()
				.setSuggesters(Arrays.asList("a"))
				.build().toString();

		assertThat(query, containsString("suggest.dictionary=a"));
	}

	@Test
	public void testScientificNameSuggesters() {
		var query = new AutoCompleteBuilder()
				.setSuggesters(Arrays.asList("scientific-name"))
				.build().toString();

		assertThat(query, containsString("suggest.dictionary=scientific-name"));
	}

	@Test
	public void pageSizeDefaults() {
		var query = new AutoCompleteBuilder()
				.setSuggesters(Arrays.asList("a"))
				.build().toString();
		assertThat(query, containsString("suggest.count=5"));
	}
}
