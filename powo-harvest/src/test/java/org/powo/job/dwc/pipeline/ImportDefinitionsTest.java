package org.powo.job.dwc.pipeline;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.powo.harvest.jobconfig.NonOwnedImportDefinitionsConfiguration;
import org.powo.harvest.jobconfig.OwnedImportDefinitionsConfiguration;
import org.powo.harvest.jobconfig.TaxonImportDefinitionsConfiguration;
import org.powo.job.dwc.taxon.TaxonRecord;

public class ImportDefinitionsTest {

	public static ImportDefinitions configuredDefinitions() {
		var taxon = new TaxonImportDefinitionsConfiguration();
		var owned = new OwnedImportDefinitionsConfiguration();
		var nonOwned = new NonOwnedImportDefinitionsConfiguration();
		var definitions = new ArrayList<ImportDefinition<?>>();
		definitions.add(taxon.taxonImportDefinition());
		definitions.add(taxon.taxonLinkImportDefinition());
		definitions.add(taxon.authorityLinkingImportDefinition());
		definitions.add(owned.descriptionImportDefinition(null));
		definitions.add(owned.identifierImportDefinition(null));
		definitions.add(owned.identificationImportDefinition(null));
		definitions.add(owned.distributionImportDefinition(null));
		definitions.add(owned.measurementOrFactImportDefinition(null));
		definitions.add(owned.vernacularNameImportDefinition(null));
		definitions.add(nonOwned.conceptImportDefinition(null));
		definitions.add(nonOwned.imageImportDefinition(null));
		definitions.add(nonOwned.referenceImportDefinition(null));
		definitions.add(nonOwned.typeAndSpecimenImportDefinition(null));
		return new ImportDefinitions(definitions);
	}

	@Test
	public void testConfiguredDefinitionsCoverAllFiles() {
		var definitions = configuredDefinitions();
		assertEquals(13, definitions.all().size());
		assertEquals(10, definitions.extensions().size());
		assertEquals("importCoreFile", definitions.forStep("importCoreFile").stepName());
		assertEquals("importLinksOnly", definitions.forStep("importLinksOnly").stepName());
		assertEquals("linkTaxonAuthorities", definitions.forStep("linkTaxonAuthorities").stepName());
		assertFalse(definitions.forStep("importCoreFile").isExtension());
		assertFalse(definitions.forStep("importLinksOnly").isExtension());
		assertFalse(definitions.forStep("linkTaxonAuthorities").isExtension());
		assertTrue(definitions.forStep("processDescriptionFile").isExtension());
	}

	@Test
	public void testExtensionsAreSortedByOrder() {
		var extensions = configuredDefinitions().extensions();
		var stepNames = extensions.stream().map(ImportDefinition::stepName).toList();
		assertEquals(List.of(
				"processDescriptionFile",
				"processTermFile",
				"processImageFile",
				"processReferenceFile",
				"processIdentifierFile",
				"processIdentificationFile",
				"processDistributionFile",
				"processMeasurementOrFactFile",
				"processVernacularNameFile",
				"processTypeAndSpecimenFile"), stepNames);
	}

	@Test
	public void testSkipLimitsArePreserved() {
		var definitions = configuredDefinitions();
		assertEquals(50000, definitions.forStep("processDescriptionFile").skipLimit());
		assertEquals(10000, definitions.forStep("processTermFile").skipLimit());
		assertEquals(10000, definitions.forStep("importCoreFile").skipLimit());
		assertEquals(10000, definitions.forStep("importLinksOnly").skipLimit());
	}

	@Test
	public void testUnknownStepThrows() {
		var definitions = configuredDefinitions();
		assertThrows(IllegalArgumentException.class, () -> definitions.forStep("missing"));
	}

	@Test
	public void testDuplicateStepThrows() {
		var definition = ImportDefinition.core("core", "sameStep", 10,
				(conversionService, imagePrefix) -> null, context -> null);
		assertThrows(IllegalArgumentException.class, () -> new ImportDefinitions(List.of(definition, definition)));
	}

	@Test
	public void testProcessorForResolvesDefinition() throws Exception {
		var fixture = new ImportContextTestFixture();
		fixture.replay();
		var definition = ImportDefinition.core("core", "testStep", 10,
				(conversionService, imagePrefix) -> null,
				context -> record -> null);
		var definitions = new ImportDefinitions(List.of(definition));
		var processor = definitions.processorFor("testStep", fixture.context);
		assertNull(processor.process(new TaxonRecord()));
		fixture.verify();
	}

}
