package org.powo.persistence.solr;

import java.util.List;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.core.StringContains.containsString;
import org.apache.solr.client.solrj.SolrQuery;
import org.junit.jupiter.api.Test;
import org.powo.persistence.solr.QueryBuilder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class QueryBuilderTest {

	@SuppressWarnings("unused")
	private static Logger logger = LoggerFactory.getLogger(QueryBuilderTest.class);
	
	@Test
	public void BasicFilterQuery() {
		QueryBuilder queryBuilder = new QueryBuilder().addParam("test", "blarg");
		assertEquals("test:blarg", queryBuilder.build().getQuery());
		queryBuilder.addParam("anotherParam", "blarg");
		assertEquals("test:blarg AND anotherParam:blarg", queryBuilder.build().getQuery());
	}

	@Test
	public void RangeFacet() {
		QueryBuilder querybuilder = new QueryBuilder();
		SolrQuery query = querybuilder.addParam("published", "blarg TO blarg").build();
		List<String> filterQueries = Arrays.asList(query.getFilterQueries());
		assertTrue(filterQueries.contains("taxon.name_published_in_year_i:[blarg TO blarg]"));
	}

	@Test
	public void MainFilterQuery() {
		QueryBuilder querybuilder = new QueryBuilder();
		SolrQuery query = querybuilder.addParam("q", "blarg").build();
		String[] expectedTerms = {
				"taxon.scientific_name_s_lower:\"blarg\"",
				"taxon.family_s_lower:\"blarg\"",
				"taxon.genus_s_lower:\"blarg\"",
				"taxon.specific_epithet_s_lower:\"blarg\"",
				"taxon.vernacular_names_t:\"blarg\"~10",
				"taxon.name_published_in_s_lower:\"blarg\"",
				"taxon.scientific_name_authorship_t:\"blarg\"",
				"taxon.description_appearance_t:\"blarg\"~10",
				"taxon.description_inflorescence_t:\"blarg\"~10",
				"taxon.description_fruit_t:\"blarg\"~10",
				"taxon.description_leaves_t:\"blarg\"~10",
				"taxon.description_flower_t:\"blarg\"~10",
				"taxon.description_seed_t:\"blarg\"~10",
				"taxon.description_vegitativePropagation_t:\"blarg\"~10",
				"taxon.distribution_ss_lower:\"blarg\""};

		for(String term : expectedTerms) {
			assertThat(query.getQuery(), containsString(term));
		}
	}

	@Test
	public void compoundQuery() {
		SolrQuery q = new QueryBuilder().addParam("q", "leaf:pinnately compound,location:africa,blarg").build();
		assertThat(q.getQuery(), containsString("taxon.description_leaf_t:\"pinnately compound\"~10"));
		assertThat(q.getQuery(), containsString("taxon.distribution_ss_lower:\"africa\""));
		assertThat(q.getQuery(), containsString("taxon.scientific_name_s_lower:\"blarg\""));
	}

	@Test
	public void pageParametersSetRowsAndStart() {
		var query = new QueryBuilder()
				.addParam("page.size", "10")
				.addParam("page", "2")
				.build();
		assertEquals(10, query.getRows(), "Page size should set rows");
		assertEquals(20, query.getStart(), "Page number should set start from rows");
	}

	@Test
	public void pageNumberWithoutPageSizeUsesDefaultRows() {
		var query = new QueryBuilder()
				.addParam("page", "2")
				.build();
		assertEquals(48, query.getStart(), "Page number should use the default row count");
	}

	@Test
	public void pageBeforePageSizeUsesRequestedSize() {
		var query = new QueryBuilder()
				.addParam("page", "1")
				.addParam("page.size", "25")
				.build();
		assertEquals(25, query.getRows(), "Page size should set rows");
		assertEquals(25, query.getStart(), "Page number should be rescaled when page size is set later");
	}

	@Test
	public void pageSizeChangeRescalesExistingStart() {
		var query = new QueryBuilder()
				.addParam("page.size", "10")
				.addParam("page", "2")
				.addParam("page.size", "25")
				.build();
		assertEquals(25, query.getRows(), "Page size should set rows");
		assertEquals(50, query.getStart(), "Existing start should be rescaled for the new page size");
	}
}
