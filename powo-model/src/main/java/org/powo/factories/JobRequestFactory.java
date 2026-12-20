package org.powo.factories;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

import org.powo.api.job.JobLaunchRequest;
import org.powo.model.constants.ContentType;
import org.powo.model.constants.TaxonMode;
import org.powo.model.registry.Resource;

/**
 * Builds job launch requests from a resource and its organisation.
 * The job parameters are derived at launch time and are never stored.
 */
public class JobRequestFactory {

	public static final String HARVEST_JOB = "DarwinCoreArchiveHarvesting";

	public static final String REINDEX_JOB = "ReIndex";

	private JobRequestFactory() { }

	public static JobLaunchRequest harvest(Resource resource) {
		Map<String, String> parameters = new HashMap<>();
		parameters.put("authority.name", resource.getOrganisation().getIdentifier());
		parameters.put("authority.uri", resource.getUri());
		parameters.put("resource.identifier", resource.getIdentifier());
		parameters.put("prefix", resource.getImagePrefix() == null ? "" : resource.getImagePrefix());

		TaxonMode taxonMode = resource.getTaxonMode() == null ? TaxonMode.NONE : resource.getTaxonMode();
		parameters.put("taxon.processing.mode", taxonMode.getProcessingMode());

		Set<ContentType> skipped = resource.getSkippedContentTypes();
		for (ContentType contentType : ContentType.values()) {
			boolean skip = skipped != null && skipped.contains(contentType);
			parameters.put(contentType.getJobParameter(),
					skip ? contentType.getSkipMode() : contentType.getImportMode());
		}

		return new JobLaunchRequest(HARVEST_JOB, parameters);
	}

	public static JobLaunchRequest reindex() {
		return new JobLaunchRequest(REINDEX_JOB, Collections.emptyMap());
	}
}
