package org.powo.model.constants;

import static org.hamcrest.Matchers.hasItems;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.powo.model.constants.DescriptionType.*;

import com.google.common.collect.Lists;

import org.junit.jupiter.api.Test;

public class DescriptionTypeTest {

	@Test
	public void testFromUriString() {
		assertEquals(fromString("http://rs.gbif.org/vocabulary/gbif/descriptionType/habitat"), habitat);
	}

	@Test
	public void testFromIdentifier() {
		assertEquals(fromString("habitat"), habitat);
	}

	@Test
	public void testFromHierarchicalIdentifier() {
		assertEquals(fromString("morphology:reproductive:flower:perianth"), morphologyReproductiveFlowerPerianth);
	}

	@Test
	public void testUnknownUri() {
		assertThrows(IllegalArgumentException.class,
				() -> fromString("http://totally.not.a.real.url.com/habitat"));
	}

	@Test
	public void testUnknownIdentifier() {
		assertThrows(IllegalArgumentException.class, () -> fromString("notARealDescription"));
	}

	@Test
	public void testInvalidHierarchy() {
		assertThrows(IllegalArgumentException.class,
				() -> fromString("morphology:leaf:flowers:corolla"));
	}

	@Test
	public void testGetAll() {
		assertThat(getAll(use), hasItems(use, useAnimalFoodFlowers, useFoodStarches));
	}

	@Test
	public void testIsA() {
		assertTrue(morphologyReproductiveFlower.isA(morphology));
		assertTrue(useAnimalFoodGrainsCereals.isA(use));
		assertTrue(use.isA(use));
	}

	@Test
	public void testGetTypeHierarchy() {
		assertTrue(morphologyReproductiveFlower.isA(morphology));
		assertTrue(useAnimalFoodGrainsCereals.isA(use));
		assertTrue(use.isA(use));

		assertEquals(Lists.newArrayList(use, useAnimalFood, useAnimalFoodGrainsCereals), useAnimalFoodGrainsCereals.getTypeHierarchy());
	}
}
