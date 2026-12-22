package org.powo.api.job;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.gbif.dwc.terms.DwcTerm;
import org.gbif.dwc.terms.GbifTerm;
import org.gbif.dwc.terms.Term;
import org.junit.jupiter.api.Test;
import org.powo.model.compare.TermComparator;

public class DarwinCorePropertyMapTest {

	@Test
	public void supportedConceptsHaveProperties() {
		var concepts = new Term[] {
				DwcTerm.Taxon, GbifTerm.Description, GbifTerm.Distribution, GbifTerm.Identifier,
				DwcTerm.MeasurementOrFact, GbifTerm.VernacularName, ExtendedAcTerm.Multimedia,
				GbifTerm.TypesAndSpecimen, GbifTerm.Reference, SkosTerm.Concept
		};
		var comparator = new TermComparator();
		for (var concept : concepts) {
			var properties = DarwinCorePropertyMap.getPropertyMap(concept);
			assertFalse(properties.isEmpty(), concept + " should have properties");
			for (var entry : properties.entrySet()) {
				assertTrue(entry.getValue() != null && !entry.getValue().isEmpty(),
						entry.getKey() + " should map to a property");
			}
			var sortedTerms = DarwinCorePropertyMap.getConceptTerms(concept);
			assertTrue(sortedTerms.size() == properties.size(), concept + " should expose every property term");
			var previous = sortedTerms.first();
			for (var term : sortedTerms) {
				assertTrue(comparator.compare(previous, term) <= 0, concept + " terms should be sorted");
				previous = term;
			}
		}
	}

	@Test
	public void unsupportedConceptThrows() {
		var exception = assertThrows(IllegalArgumentException.class,
				() -> DarwinCorePropertyMap.getConceptTerms(GbifTerm.Image));
		assertTrue(exception.getMessage().contains("is not a supported term"));
		assertThrows(IllegalArgumentException.class, () -> DarwinCorePropertyMap.getPropertyMap(GbifTerm.Image));
	}
}
