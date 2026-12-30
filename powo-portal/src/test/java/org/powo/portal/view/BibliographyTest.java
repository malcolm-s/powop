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
package org.powo.portal.view;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;

import org.powo.model.Description;
import org.powo.model.Reference;
import org.powo.model.Taxon;
import org.powo.model.constants.TaxonomicStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.google.common.collect.ImmutableSet;
import com.google.common.collect.Iterators;

public class BibliographyTest {

	private Taxon taxon;

	@BeforeEach
	public void setUp() {
		this.taxon = new Taxon();
	}

	@Test
	public void testAcceptedFilter() {
		var acceptedIn = new Reference();
		acceptedIn.setSubject("Accepted");
		taxon.setReferences(ImmutableSet.<Reference>of(acceptedIn));

		var bib = new Bibliography(taxon);
		assertEquals(1, bib.getAccepted().size());
		assertEquals(null, bib.getLiturature());
	}

	@Test
	public void testSynonymFilter() {
		var acceptedIn = new Reference();
		acceptedIn.setSubject("Synonym");
		taxon.setReferences(ImmutableSet.<Reference>of(acceptedIn));

		var bib = new Bibliography(taxon);
		assertEquals(1, bib.getNotAccepted().size());
		assertEquals(null, bib.getLiturature());
	}

	@Test
	public void testCollectingReferencesFromSynonyms() {
		var nameReference = new Reference();
		var descriptionReference = new Reference();
		var description = new Description();
		var synonym = new Taxon();

		description.setReferences(ImmutableSet.<Reference>of(descriptionReference));
		synonym.setTaxonomicStatus(TaxonomicStatus.Synonym);
		synonym.setReferences(ImmutableSet.<Reference>of(nameReference));
		synonym.setDescriptions(ImmutableSet.<Description>of(description));
		taxon.setSynonymNameUsages(ImmutableSet.<Taxon>of(synonym));

		var bib = new Bibliography(taxon);
		assertEquals(1, bib.getLiturature().size(), "accepted name should have description reference from synonym");
		assertEquals(descriptionReference, Iterators.getOnlyElement(bib.getLiturature().get("Literature").iterator()));
	}

	@Test
	public void testIgnoringReferencesInSynonyms() {
		var nameReference = new Reference();
		var descriptionReference = new Reference();
		var description = new Description();

		description.setReferences(ImmutableSet.<Reference>of(descriptionReference));
		taxon.setTaxonomicStatus(TaxonomicStatus.Synonym);
		taxon.setReferences(ImmutableSet.<Reference>of(nameReference));
		taxon.setDescriptions(ImmutableSet.<Description>of(description));

		var bib = new Bibliography(taxon);
		assertEquals(1, bib.getLiturature().size(), "synonym should have reference attached to name");
		assertEquals(nameReference, Iterators.getOnlyElement(bib.getLiturature().get("Literature").iterator()));
	}

	@Test
	public void testDefaultSortIsAlphabetical() {
		taxon.setReferences(ImmutableSet.of(
				reference("Accepted", "Zeta 2020", "2020"),
				reference("Accepted", "Alpha 2010", "2010"),
				reference("Accepted", "Beta 2000", "2000")));

		var bib = new Bibliography(taxon);

		assertEquals(List.of("Alpha 2010", "Beta 2000", "Zeta 2020"), citations(bib.getAccepted()));
		assertEquals("citation", bib.getSort());
	}

	@Test
	public void testNewestFirstSort() {
		taxon.setReferences(ImmutableSet.of(
				reference("Accepted", "Alpha 2010", "2010"),
				reference("Accepted", "Zeta 2020", "2020"),
				reference("Accepted", "Beta 2000", "2000"),
				reference("Accepted", "Gamma", null)));

		var bib = new Bibliography(taxon, "newest");

		assertEquals(List.of("Zeta 2020", "Alpha 2010", "Beta 2000", "Gamma"), citations(bib.getAccepted()));
		assertEquals("newest", bib.getSort());
	}

	@Test
	public void testOldestFirstSort() {
		taxon.setReferences(ImmutableSet.of(
				reference("Accepted", "Alpha 2010", "2010"),
				reference("Accepted", "Zeta 2020", "2020"),
				reference("Accepted", "Beta 2000", "2000"),
				reference("Accepted", "Gamma", null)));

		var bib = new Bibliography(taxon, "oldest");

		assertEquals(List.of("Beta 2000", "Alpha 2010", "Zeta 2020", "Gamma"), citations(bib.getAccepted()));
	}

	@Test
	public void testInvalidSortFallsBackToCitation() {
		assertEquals("citation", Bibliography.normalizeSort("unknown"));
		assertEquals("citation", Bibliography.normalizeSort(null));
	}

	@Test
	public void testCitationLinksUrls() {
		var reference = reference("Accepted", "See https://example.org/plants?id=1.", "2020");

		var bib = new Bibliography(taxon);

		assertEquals("See <a href=\"https://example.org/plants?id=1\">https://example.org/plants?id=1</a>.",
				bib.citation(reference));
	}

	private Reference reference(String subject, String citation, String date) {
		var reference = new Reference();
		reference.setSubject(subject);
		reference.setBibliographicCitation(citation);
		reference.setDate(date);
		return reference;
	}

	private List<String> citations(Iterable<Reference> references) {
		var result = new ArrayList<String>();
		for (var reference : references) {
			result.add(reference.getBibliographicCitation());
		}
		return result;
	}
}
