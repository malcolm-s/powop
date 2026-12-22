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

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.powo.model.Taxon;
import org.powo.model.constants.DescriptionType;
import org.powo.model.constants.Location;
import org.powo.persistence.repository.TaxonRepository;
import org.powo.test.DataManagementSupport;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.data.domain.Example;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@ExtendWith(SpringExtension.class)
@DataJpaTest(showSql = false)
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Transactional(propagation = Propagation.NOT_SUPPORTED)
public class TaxonDaoIntegrationTest {

	@Autowired
	private TaxonRepository taxons;

	@Autowired
	private DataManagementSupport data;

	@BeforeEach
	public void setUp() {
		var taxon1 = data.createTaxon("Aus", "1", null, null, "Aaceae", null, new Location[] {});
		data.createDescription(taxon1, DescriptionType.habitat, "Lorem ipsum", null);
		var taxon2 = data.createTaxon("Aus bus", "2", taxon1, null, "Aaceae", null,
				new Location[] {Location.AUSTRALASIA, Location.BRAZIL, Location.CARIBBEAN });
		var taxon3 = data.createTaxon("Aus ceus", "3", taxon1, null, "Aaceae", null,
				new Location[] {Location.NEW_ZEALAND });
		data.createTaxon("Aus deus", "4", null, taxon2, "Aaceae", null, new Location[] {});
		data.createTaxon("Aus eus", "5", null, taxon3, null, null, new Location[] {});
		data.createTaxon("Alania", "urn:kew.org:wcs:taxon:294463", null, null, null, null,
				new Location[] {Location.NSW});
		data.createTaxon(null, "6", null, null, null, null, new Location[] {});
		data.save();
	}

	@AfterEach
	public void tearDown() {
		data.clear();
	}

	@Test
	public void testFindByExample() {
		var example = new Taxon();
		example.setFamily("Aaceae");
		var results = taxons.findAll(Example.of(example));
		assertEquals(4, results.size(), "There should be 4 results");
	}
}
