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

import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.powo.model.Image;
import org.powo.model.constants.Location;
import org.powo.persistence.repository.ImageRepository;
import org.powo.test.DataManagementSupport;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@ExtendWith(SpringExtension.class)
@DataJpaTest(showSql = false)
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Transactional(propagation = Propagation.NOT_SUPPORTED)
public class ImageRepositoryQueryIntegrationTest {

	@Autowired
	private ImageRepository images;

	@Autowired
	private DataManagementSupport data;

	@BeforeEach
	public void setUp() {
		var organisation = data.createSource("testOrg", "http://example.org", "Test Organisation");
		var ausTaxon = data.createTaxon("Aus", "aus", null, null, "Aaceae", organisation, new Location[] {});
		ausTaxon.setGenus("Aus");
		var busTaxon = data.createTaxon("Bus", "bus", null, null, "Aaceae", organisation, new Location[] {});
		busTaxon.setGenus("Bus");
		var cusTaxon = data.createTaxon("Cus", "cus", null, null, "Baceae", organisation, new Location[] {});
		cusTaxon.setGenus("Cus");

		var low = data.createImage("low", "image-low", organisation, ausTaxon, null);
		low.setRating(1.0);
		var high = data.createImage("high", "image-high", organisation, ausTaxon, null);
		high.setRating(9.0);
		var mid = data.createImage("mid", "image-mid", organisation, ausTaxon, null);
		mid.setRating(5.0);
		var otherGenus = data.createImage("other genus", "image-bus", organisation, busTaxon, null);
		otherGenus.setRating(7.0);
		var otherFamily = data.createImage("other family", "image-cus", organisation, cusTaxon, null);
		otherFamily.setRating(10.0);
		data.save();
	}

	@AfterEach
	public void tearDown() {
		data.clear();
	}

	@Test
	public void findByFamilyReturnsImagesOrderedByRating() {
		var results = images.findByFamily("Aaceae", Pageable.unpaged());
		assertEquals(List.of("image-high", "image-bus", "image-mid", "image-low"), identifiers(results));
	}

	@Test
	public void findByFamilyAppliesPaging() {
		var firstPage = images.findByFamily("Aaceae", PageRequest.of(0, 2));
		var secondPage = images.findByFamily("Aaceae", PageRequest.of(1, 2));
		assertEquals(List.of("image-high", "image-bus"), identifiers(firstPage));
		assertEquals(List.of("image-mid", "image-low"), identifiers(secondPage));
	}

	@Test
	public void findByFamilyAndGenusReturnsImagesOrderedByRating() {
		var results = images.findByFamilyAndGenus("Aaceae", "Aus", Pageable.unpaged());
		assertEquals(List.of("image-high", "image-mid", "image-low"), identifiers(results));
	}

	@Test
	public void findByFamilyAndGenusAppliesPaging() {
		var firstPage = images.findByFamilyAndGenus("Aaceae", "Aus", PageRequest.of(0, 2));
		var secondPage = images.findByFamilyAndGenus("Aaceae", "Aus", PageRequest.of(1, 2));
		assertEquals(List.of("image-high", "image-mid"), identifiers(firstPage));
		assertEquals(List.of("image-low"), identifiers(secondPage));
	}

	private static List<String> identifiers(List<Image> results) {
		return results.stream().map(Image::getIdentifier).toList();
	}
}
