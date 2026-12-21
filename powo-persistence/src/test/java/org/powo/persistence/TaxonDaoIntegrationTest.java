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

import static org.junit.Assert.assertEquals;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.powo.model.Taxon;
import org.powo.model.constants.DescriptionType;
import org.powo.model.constants.Location;
import org.powo.pager.Page;
import org.springframework.test.context.ContextConfiguration;

@ContextConfiguration(classes = PersistenceTestConfiguration.class)
public class TaxonDaoIntegrationTest extends AbstractPersistenceTest {

	@Before
	public final void setUp() throws Exception {
		super.doSetUp();
	}

	@After
	public final void tearDown() throws Exception {
		super.doTearDown();
	}

	@Override
	public final void setUpTestData() {
		Taxon taxon1 = createTaxon("Aus", "1", null, null, "Aaceae", null, new Location[] {});
		createDescription(taxon1, DescriptionType.habitat, "Lorem ipsum", null);
		Taxon taxon2 = createTaxon("Aus bus", "2", taxon1, null, "Aaceae", null,
				new Location[] {Location.AUSTRALASIA, Location.BRAZIL, Location.CARIBBEAN });
		Taxon taxon3 = createTaxon("Aus ceus", "3", taxon1, null, "Aaceae", null,
				new Location[] {Location.NEW_ZEALAND });
		createTaxon("Aus deus", "4", null, taxon2, "Aaceae", null, new Location[] {});
		createTaxon("Aus eus", "5", null, taxon3, null, null, new Location[] {});
		createTaxon("Alania", "urn:kew.org:wcs:taxon:294463", null, null, null, null,
				new Location[] {Location.NSW});
		createTaxon(null, "6", null, null, null, null, new Location[] {});
	}

	/**
	 * Test method for {@link org.powo.persistence.dao.hibernate.TaxonDaoImpl#searchByExample(org.powo.model.Taxon, boolean, boolean)}.
	 */
	@Test
	public void testFindByExample() {
		Taxon example = new Taxon();
		example.setFamily("Aaceae");
		Page<Taxon> results = getTaxonDao().searchByExample(example, false, false);
		assertEquals("There should be 4 results", new Integer(4), results.getTotalResults());
	}
}
