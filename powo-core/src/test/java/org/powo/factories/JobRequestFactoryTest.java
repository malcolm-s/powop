package org.powo.factories;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.util.Set;

import org.junit.jupiter.api.Test;
import org.powo.model.constants.ContentType;
import org.powo.model.constants.TaxonMode;
import org.powo.model.registry.Organisation;
import org.powo.model.registry.Resource;

public class JobRequestFactoryTest {

	private Resource resource(TaxonMode taxonMode, Set<ContentType> skippedContentTypes) {
		var organisation = new Organisation();
		organisation.setIdentifier("org-1");
		var resource = new Resource();
		resource.setIdentifier("res-1");
		resource.setUri("https://example.org/archive.zip");
		resource.setOrganisation(organisation);
		resource.setImagePrefix("https://images.example.org/");
		resource.setTaxonMode(taxonMode);
		resource.setSkippedContentTypes(skippedContentTypes);
		return resource;
	}

	private String harvestTaxonMode(TaxonMode mode) {
		return JobRequestFactory.harvest(resource(mode, Set.of())).getParameters().get("taxon.processing.mode");
	}

	@Test
	public void testHarvestParametersIncludeResourceOptions() {
		var request = JobRequestFactory.harvest(
				resource(TaxonMode.NAMES, Set.of(ContentType.Image, ContentType.Reference)));
		var parameters = request.getParameters();
		assertEquals(JobRequestFactory.HARVEST_JOB, request.getJob());
		assertEquals("org-1", parameters.get("authority.name"));
		assertEquals("https://example.org/archive.zip", parameters.get("authority.uri"));
		assertEquals("res-1", parameters.get("resource.identifier"));
		assertEquals("https://images.example.org/", parameters.get("prefix"));
		assertEquals("IMPORT_NAMES", parameters.get("taxon.processing.mode"));
		assertNotNull(parameters.get("attempt"));
	}

	@Test
	public void testEveryTaxonModeMapsToProcessingMode() {
		assertEquals("IMPORT_NAMES", harvestTaxonMode(TaxonMode.NAMES));
		assertEquals("IMPORT_TAXONOMY", harvestTaxonMode(TaxonMode.TAXONOMY));
		assertEquals("SKIP_TAXA", harvestTaxonMode(TaxonMode.NONE));
		assertEquals("SKIP_TAXA", harvestTaxonMode(null));
	}

	@Test
	public void testSkippedContentTypesUseSkipModes() {
		var skipped = Set.of(ContentType.Image, ContentType.Reference);
		var parameters = JobRequestFactory.harvest(resource(TaxonMode.TAXONOMY, skipped)).getParameters();
		for (var contentType : ContentType.values()) {
			var expected = skipped.contains(contentType)
					? contentType.getSkipMode() : contentType.getImportMode();
			assertEquals(expected, parameters.get(contentType.getJobParameter()), contentType.name());
		}
	}

	@Test
	public void testMissingSkippedContentTypesImportAllContent() {
		var parameters = JobRequestFactory.harvest(resource(TaxonMode.NONE, null)).getParameters();
		for (var contentType : ContentType.values()) {
			assertEquals(contentType.getImportMode(), parameters.get(contentType.getJobParameter()),
					contentType.name());
		}
	}

	@Test
	public void testReindexRequestHasOnlyAttemptParameter() {
		var request = JobRequestFactory.reindex();
		assertEquals(JobRequestFactory.REINDEX_JOB, request.getJob());
		assertEquals(Set.of("attempt"), request.getParameters().keySet());
		assertNotNull(request.getParameters().get("attempt"));
	}

}
