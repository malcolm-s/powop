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
import static org.junit.jupiter.api.Assertions.assertNotNull;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.powo.model.constants.DescriptionType;
import org.powo.model.constants.Location;
import org.powo.persistence.repository.ImageRepository;
import org.powo.persistence.repository.TaxonRepository;
import org.powo.test.DataManagementSupport;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionCallbackWithoutResult;

@ExtendWith(SpringExtension.class)
@DataJpaTest(showSql = false)
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Transactional(propagation = Propagation.NOT_SUPPORTED)
public class LazyLoadingIntegrationTest {

	@Autowired
	private TaxonRepository taxons;

	@Autowired
	private ImageRepository images;

	@Autowired
	private DataManagementSupport data;

	@BeforeEach
	public void setUp() {
		var organisation = data.createSource("testOrg1", "http://example.org", "Test Organisation");
		var reference = data.createReference("urn:lsid:example.com:reference:1", "Test title", "Test author");

		var taxon1 = data.createTaxon("Aus", "urn:lsid:example.com:taxon:1", null,
				null, null, organisation, new Location[] {});
		data.createDescription(taxon1, DescriptionType.associations, "Lorem ipsum", reference);
		var taxon2 = data.createTaxon("Aus bus", "urn:lsid:example.com:taxon:2",
				taxon1, null, null, null, new Location[] {Location.AUSTRALASIA,
				Location.BRAZIL, Location.CARIBBEAN });
		var taxon3 = data.createTaxon("Aus ceus", "urn:lsid:example.com:taxon:3",
				taxon1, null, null, null, new Location[] {Location.NEW_ZEALAND });
		data.createTaxon("Aus deus", "urn:lsid:example.com:taxon:4",
				null, taxon2, null, null, new Location[] {});
		data.createTaxon("Aus eus", "urn:lsid:example.com:taxon:5",
				null, taxon3, null, null, new Location[] {});
		data.createImage("Aus aus", "image1", null, taxon1, null);
		data.save();
	}

	@AfterEach
	public void tearDown() {
		data.clear();
	}

	@Test
	public void lazyAssociationsLoadInsideTransaction() {
		data.inTransaction(new TransactionCallbackWithoutResult() {
			@Override
			protected void doInTransactionWithoutResult(TransactionStatus status) {
				var taxon = taxons.findByIdentifier("urn:lsid:example.com:taxon:1").orElseThrow();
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
