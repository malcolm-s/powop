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
import static org.junit.Assert.assertNotNull;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.powo.model.constants.DescriptionType;
import org.powo.model.constants.Location;
import org.powo.persistence.repository.ImageRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.TransactionCallbackWithoutResult;

@ContextConfiguration(classes = PersistenceTestConfiguration.class)
public class LazyLoadingIntegrationTest extends AbstractPersistenceTest {

	@Autowired
	private ImageRepository images;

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
		var organisation = createSource("testOrg1", "http://example.org", "Test Organisation");
		var reference = createReference("urn:lsid:example.com:reference:1", "Test title", "Test author");

		var taxon1 = createTaxon("Aus", "urn:lsid:example.com:taxon:1", null,
				null, null, organisation, new Location[] {});
		createDescription(taxon1, DescriptionType.associations, "Lorem ipsum", reference);
		var taxon2 = createTaxon("Aus bus", "urn:lsid:example.com:taxon:2",
				taxon1, null, null, null, new Location[] {Location.AUSTRALASIA,
				Location.BRAZIL, Location.CARIBBEAN });
		var taxon3 = createTaxon("Aus ceus", "urn:lsid:example.com:taxon:3",
				taxon1, null, null, null, new Location[] {Location.NEW_ZEALAND });
		createTaxon("Aus deus", "urn:lsid:example.com:taxon:4",
				null, taxon2, null, null, new Location[] {});
		createTaxon("Aus eus", "urn:lsid:example.com:taxon:5",
				null, taxon3, null, null, new Location[] {});
		createImage("Aus aus", "image1", null, taxon1, null);
	}

	@Test
	public void lazyAssociationsLoadInsideTransaction() {
		inTransaction(new TransactionCallbackWithoutResult() {
			@Override
			protected void doInTransactionWithoutResult(TransactionStatus status) {
				var taxon = getTaxonRepository().findByIdentifier("urn:lsid:example.com:taxon:1").orElseThrow();
				assertEquals(1, taxon.getDescriptions().size());
				var description = taxon.getDescriptions().iterator().next();
				assertEquals(1, description.getReferences().size());
				assertEquals("urn:lsid:example.com:reference:1",
						description.getReferences().iterator().next().getIdentifier());
				assertEquals(1, taxon.getImages().size());
				var image = images.findByIdentifier("image1").orElseThrow();
				assertNotNull(image.getTaxon());
				assertEquals("urn:lsid:example.com:taxon:1", image.getTaxon().getIdentifier());
			}
		});
	}
}
