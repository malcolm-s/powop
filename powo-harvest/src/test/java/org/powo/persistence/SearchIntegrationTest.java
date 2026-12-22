/*
 * This is eMonocot, a global online biodiversity information resource.
 *
 * Copyright © 2011–2015 The Board of Trustees of the Royal Botanic Gardens, Kew and The University of Oxford
 *
 * eMonocot is free software: you can redistribute it and/or modify it under the terms of the
 * GNU Affero General Public License as published by the Free Software Foundation, either version 3
 * of the License, or (at your option) any later version.
 *
 * eMonocot is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even
 * the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Affero General Public License for more details.
 *
 * The complete text of the GNU Affero General Public License is in the source repository as the file
 * ‘COPYING’.  It is also available from <http://www.gnu.org/licenses/>.
 */
package org.powo.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.util.Arrays;
import java.util.List;

import org.apache.solr.client.solrj.SolrClient;
import org.apache.solr.client.solrj.SolrQuery;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.extension.ExtendWith;
import org.powo.api.SearchableObjectService;
import org.powo.harvest.boot.HarvestTestConfiguration;
import org.powo.model.constants.DescriptionType;
import org.powo.model.constants.Location;
import org.powo.persistence.solr.AutoCompleteBuilder;
import org.powo.persistence.solr.QueryBuilder;
import org.powo.test.DataManagementSupport;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.test.context.TestPropertySource;

@ExtendWith(SpringExtension.class)
@Tag("solr")
@TestPropertySource(properties = "solr.indexing.enabled=true")
@ContextConfiguration(classes = HarvestTestConfiguration.class)
public class SearchIntegrationTest {

	@Autowired
	private SolrClient solrServer;

	@Autowired
	private SearchableObjectService searchableObjectService;

	@Autowired
	private DataManagementSupport data;

	@BeforeEach
	public void setUp() {
		setUpTestData();
		data.save();
	}

	@AfterEach
	public void tearDown() throws Exception {
		data.clear();
		solrServer.deleteByQuery("*:*");
	}

	private void setUpTestData() {
		var taxon1 = data.createTaxon("Aus", "1", null, null, "Aaceae", null, new Location[] {}); data.createDescription(taxon1, DescriptionType.habitat, "Lorem ipsum", null);
		var taxon2 = data.createTaxon("Aus bus", "2", taxon1, null, "Aaceae", null, new Location[] {Location.AUSTRALASIA, Location.BRAZIL, Location.CARIBBEAN });
		var taxon3 = data.createTaxon("Aus ceus", "3", taxon1, null, "Aaceae", null, new Location[] {Location.NEW_ZEALAND });
		data.createTaxon("Aus deus", "4", null, taxon2, "Aaceae", null, new Location[] {});
		data.createTaxon("Aus eus", "5", null, taxon3, null, null, new Location[] {});
		data.createTaxon("Alania", "urn:kew.org:wcs:taxon:294463", null, null, null, null, new Location[] {Location.NSW});
		data.createTaxon(null, "6", null, null, null, null, new Location[] {});
	}

	@Test
	public final void testSearch() throws Exception {
		SolrQuery query = new QueryBuilder().addParam("any", "Aus").build();
		var results = searchableObjectService.search(query);
		assertEquals(1, results.getResults().size(), "There should be 1 taxa matching Aus");
	}

	@Test
	public final void testRestrictedSearch() throws Exception {
		SolrQuery query = new QueryBuilder()
				.addParam("location", Location.AUSTRALASIA.getName())
				.addParam("family", "Aaceae").build();

		var results = searchableObjectService.search(query);
		assertEquals(2, results.getResults().size(), "There should be 2 taxa matching Aaceae found in AUSTRALASIA");
	}

	@Test
	public final void testSearchByHigherName() throws Exception {
		SolrQuery query = new QueryBuilder().addParam("family", "Aaceae").build();
		var results = searchableObjectService.search(query);

		assertEquals(4, results.getResults().size(), "There should be 4 results");
	}

	@Test
	public final void testSearchBySynonym() throws Exception {
		SolrQuery query = new QueryBuilder().addParam("any", "Aus deus").build();
		var results = searchableObjectService.search(query);
		assertEquals(2, results.getResults().size(), "There should be 2 results, the synonym and accepted name");
	}


	/**
	 * BUG #308 As an eMonocot user when I search results by A to Z I do not
	 * understand the order of the results page.
	 */
	@Test
	public final void testSearchWithNulls() throws Exception {
		SolrQuery query = new QueryBuilder().addParam("any", "").build();
		var results = searchableObjectService.search(query);

		assertEquals(7, results.getResults().size(), "There should be 7 results");

		//assertEquals("1", results.getRecords().get(0).getIdentifier(), "The first results should be 1");
	}

	/**
	 * Leading whitespace should be trimmed
	 */
	@Test
	public final void testLeadingWhitespace() {
		boolean exceptionThrown = false;
		SolrQuery query = new QueryBuilder().addParam("any", "              Aus bus").build();
		try {
			searchableObjectService.search(query);
		} catch(Exception e) {
			exceptionThrown = true;
		}
		assertFalse(exceptionThrown, "Leading whitespace should not cause an exception to be thrown");
	}

	/**
	 * Autocomplete
	 */
	@Test
	public final void testAutocomplete() throws Exception {
		List<String> suggesters = Arrays.asList("location");
		SolrQuery query = new AutoCompleteBuilder().setQuery("Africa").pageSize(10).setSuggesters(suggesters).build();
		var matched = searchableObjectService.autocomplete(query);
	}
}
