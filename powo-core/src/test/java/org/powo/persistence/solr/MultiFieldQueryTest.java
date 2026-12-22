package org.powo.persistence.solr;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.apache.solr.client.solrj.SolrQuery;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.powo.persistence.solr.MultiFieldQuery;

import com.google.common.collect.ImmutableSet;

public class MultiFieldQueryTest {

	private SolrQuery query;
	private MultiFieldQuery mfq;

	@BeforeEach
	public void setup() {
		query = new SolrQuery();
		mfq = new MultiFieldQuery(ImmutableSet.<String>of("a_t", "b_s", "c_ss_lower"));
	}

	@Test
	public void testMultiFieldQuery() {
		mfq.addQueryOption(null, "blah de", query);
		assertEquals("q=(a_t:\"blah+de\"~10+OR+b_s:\"blah+de\"+OR+c_ss_lower:\"blah+de\")", query.toString());
	}
}
