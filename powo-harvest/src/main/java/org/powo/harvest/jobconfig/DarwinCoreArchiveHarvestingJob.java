package org.powo.harvest.jobconfig;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;

import org.powo.harvest.common.StepRunner;
import org.springframework.batch.core.JobExecution;
import org.springframework.batch.core.JobExecutionException;
import org.springframework.batch.core.Step;
import org.springframework.batch.core.StepExecution;
import org.springframework.batch.core.job.AbstractJob;

public class DarwinCoreArchiveHarvestingJob extends AbstractJob {

	private final Map<String, Step> steps = new LinkedHashMap<>();

	private final Step setTemporaryFilenames;
	private final Step getDWCArchive;
	private final Step cleanupResourcesNotModified;
	private final Step unpackDWCArchive;
	private final Step readArchiveMetadata;
	private final Step importCoreFile;
	private final Step importLinksOnly;
	private final Step processDescriptionFile;
	private final Step processTermFile;
	private final Step processImageFile;
	private final Step processReferenceFile;
	private final Step processIdentifierFile;
	private final Step processIdentificationFile;
	private final Step processDistributionFile;
	private final Step processMeasurementOrFactFile;
	private final Step processVernacularNameFile;
	private final Step processTypeAndSpecimenFile;
	private final Step cleanupResources;

	public DarwinCoreArchiveHarvestingJob(
			Step setTemporaryFilenames,
			Step getDWCArchive,
			Step cleanupResourcesNotModified,
			Step unpackDWCArchive,
			Step readArchiveMetadata,
			Step importCoreFile,
			Step importLinksOnly,
			Step processDescriptionFile,
			Step processTermFile,
			Step processImageFile,
			Step processReferenceFile,
			Step processIdentifierFile,
			Step processIdentificationFile,
			Step processDistributionFile,
			Step processMeasurementOrFactFile,
			Step processVernacularNameFile,
			Step processTypeAndSpecimenFile,
			Step cleanupResources) {
		super("DarwinCoreArchiveHarvesting");
		this.setTemporaryFilenames = register(setTemporaryFilenames);
		this.getDWCArchive = register(getDWCArchive);
		this.cleanupResourcesNotModified = register(cleanupResourcesNotModified);
		this.unpackDWCArchive = register(unpackDWCArchive);
		this.readArchiveMetadata = register(readArchiveMetadata);
		this.importCoreFile = register(importCoreFile);
		this.importLinksOnly = register(importLinksOnly);
		this.processDescriptionFile = register(processDescriptionFile);
		this.processTermFile = register(processTermFile);
		this.processImageFile = register(processImageFile);
		this.processReferenceFile = register(processReferenceFile);
		this.processIdentifierFile = register(processIdentifierFile);
		this.processIdentificationFile = register(processIdentificationFile);
		this.processDistributionFile = register(processDistributionFile);
		this.processMeasurementOrFactFile = register(processMeasurementOrFactFile);
		this.processVernacularNameFile = register(processVernacularNameFile);
		this.processTypeAndSpecimenFile = register(processTypeAndSpecimenFile);
		this.cleanupResources = register(cleanupResources);
	}

	private Step register(Step step) {
		steps.put(step.getName(), step);
		return step;
	}

	@Override
	public Step getStep(String stepName) {
		return steps.get(stepName);
	}

	@Override
	public Collection<String> getStepNames() {
		return steps.keySet();
	}

	@Override
	protected void doExecute(JobExecution execution) throws JobExecutionException {
		var runner = new StepRunner(execution, getJobRepository());
		try {
			runner.run(setTemporaryFilenames);
			var download = runner.run(getDWCArchive);

			if (isNotModified(download)) {
				runner.run(cleanupResourcesNotModified);
				runner.end("NOT_MODIFIED");
				return;
			}

			runner.run(unpackDWCArchive);
			runner.run(readArchiveMetadata);

			var context = execution.getExecutionContext();
			var taxonMode = processingMode(execution, "taxon.processing.mode", "SKIP_TAXA");
			if ("IMPORT_NAMES".equals(taxonMode)) {
				runner.run(importCoreFile);
			} else if ("IMPORT_TAXONOMY".equals(taxonMode)) {
				runner.run(importLinksOnly);
			}

			if (!"SKIP_DESCRIPTIONS".equals(processingMode(execution, "description.processing.mode", "IMPORT_DESCRIPTIONS"))
					&& context.containsKey("dwca.description.file")) {
				runner.run(processDescriptionFile);
			}
			if (!"SKIP_TERMS".equals(processingMode(execution, "term.processing.mode", "IMPORT_TERMS"))
					&& context.containsKey("dwca.term.file")) {
				runner.run(processTermFile);
			}
			if (!"SKIP_IMAGES".equals(processingMode(execution, "image.processing.mode", "IMPORT_IMAGES"))
					&& context.containsKey("dwca.image.file")) {
				runner.run(processImageFile);
			}
			if (!"SKIP_REFERENCES".equals(processingMode(execution, "reference.processing.mode", "IMPORT_REFERENCES"))
					&& context.containsKey("dwca.reference.file")) {
				runner.run(processReferenceFile);
			}
			if (!"SKIP_IDENTIFIERS".equals(processingMode(execution, "identifier.processing.mode", "IMPORT_IDENTIFIERS"))
					&& context.containsKey("dwca.identifier.file")) {
				runner.run(processIdentifierFile);
			}
			if (!"SKIP_IDENTIFICATIONS".equals(processingMode(execution, "identification.processing.mode", "IMPORT_IDENTIFICATION"))
					&& context.containsKey("dwca.identification.file")) {
				runner.run(processIdentificationFile);
			}
			if (!"SKIP_DISTRIBUTION".equals(processingMode(execution, "distribution.processing.mode", "IMPORT_DISTRIBUTION"))
					&& context.containsKey("dwca.distribution.file")) {
				runner.run(processDistributionFile);
			}
			if (!"SKIP_MEASUREMENT_OR_FACT".equals(processingMode(execution, "measurementOrFact.processing.mode", "IMPORT_MEASUREMENT_OR_FACT"))
					&& context.containsKey("dwca.measurementOrFact.file")) {
				runner.run(processMeasurementOrFactFile);
			}
			if (!"SKIP_VERNACULAR_NAME".equals(processingMode(execution, "vernacularName.processing.mode", "IMPORT_VERNACULAR_NAME"))
					&& context.containsKey("dwca.vernacularName.file")) {
				runner.run(processVernacularNameFile);
			}
			if (!"SKIP_TYPE_AND_SPECIMEN".equals(processingMode(execution, "typeAndSpecimen.processing.mode", "IMPORT_TYPE_AND_SPECIMEN"))
					&& context.containsKey("dwca.typeAndSpecimen.file")) {
				runner.run(processTypeAndSpecimenFile);
			}

			runner.run(cleanupResources);
		} finally {
			runner.finish();
		}
	}

	private static boolean isNotModified(StepExecution stepExecution) {
		return stepExecution != null
				&& "NOT_MODIFIED".equals(stepExecution.getExitStatus().getExitCode());
	}

	private static String processingMode(JobExecution execution, String key, String defaultMode) {
		var executionContext = execution.getExecutionContext();
		if (executionContext.containsKey(key)) {
			return executionContext.getString(key);
		}
		var jobParameters = execution.getJobParameters();
		if (jobParameters.getParameters().containsKey(key)) {
			return jobParameters.getString(key);
		}
		return defaultMode;
	}
}
