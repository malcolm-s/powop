package org.powo.harvest.jobconfig;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;

import org.powo.harvest.common.StepRunner;
import org.springframework.batch.core.job.JobExecution;
import org.springframework.batch.core.job.JobExecutionException;
import org.springframework.batch.core.step.Step;
import org.springframework.batch.core.step.StepExecution;
import org.springframework.batch.core.job.AbstractJob;
import org.springframework.batch.infrastructure.item.ExecutionContext;

public final class DarwinCoreArchiveHarvestingJob extends AbstractJob {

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

	public DarwinCoreArchiveHarvestingJob(Map<String, Step> availableSteps) {
		super("DarwinCoreArchiveHarvesting");
		this.setTemporaryFilenames = register(requiredStep(availableSteps, "setTemporaryFilenames"));
		this.getDWCArchive = register(requiredStep(availableSteps, "getDWCArchive"));
		this.cleanupResourcesNotModified = register(requiredStep(availableSteps, "cleanupResourcesNotModified"));
		this.unpackDWCArchive = register(requiredStep(availableSteps, "unpackDWCArchive"));
		this.readArchiveMetadata = register(requiredStep(availableSteps, "readArchiveMetadata"));
		this.importCoreFile = register(requiredStep(availableSteps, "importCoreFile"));
		this.importLinksOnly = register(requiredStep(availableSteps, "importLinksOnly"));
		this.processDescriptionFile = register(requiredStep(availableSteps, "processDescriptionFile"));
		this.processTermFile = register(requiredStep(availableSteps, "processTermFile"));
		this.processImageFile = register(requiredStep(availableSteps, "processImageFile"));
		this.processReferenceFile = register(requiredStep(availableSteps, "processReferenceFile"));
		this.processIdentifierFile = register(requiredStep(availableSteps, "processIdentifierFile"));
		this.processIdentificationFile = register(requiredStep(availableSteps, "processIdentificationFile"));
		this.processDistributionFile = register(requiredStep(availableSteps, "processDistributionFile"));
		this.processMeasurementOrFactFile = register(requiredStep(availableSteps, "processMeasurementOrFactFile"));
		this.processVernacularNameFile = register(requiredStep(availableSteps, "processVernacularNameFile"));
		this.processTypeAndSpecimenFile = register(requiredStep(availableSteps, "processTypeAndSpecimenFile"));
		this.cleanupResources = register(requiredStep(availableSteps, "cleanupResources"));
	}

	private static Step requiredStep(Map<String, Step> availableSteps, String name) {
		Step step = availableSteps.get(name);
		if (step == null) {
			throw new IllegalArgumentException("Missing step: " + name);
		}
		return step;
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

			runFileStep(runner, execution, context, "description.processing.mode", "IMPORT_DESCRIPTIONS",
					"SKIP_DESCRIPTIONS", "dwca.description.file", processDescriptionFile);
			runFileStep(runner, execution, context, "term.processing.mode", "IMPORT_TERMS",
					"SKIP_TERMS", "dwca.term.file", processTermFile);
			runFileStep(runner, execution, context, "image.processing.mode", "IMPORT_IMAGES",
					"SKIP_IMAGES", "dwca.image.file", processImageFile);
			runFileStep(runner, execution, context, "reference.processing.mode", "IMPORT_REFERENCES",
					"SKIP_REFERENCES", "dwca.reference.file", processReferenceFile);
			runFileStep(runner, execution, context, "identifier.processing.mode", "IMPORT_IDENTIFIERS",
					"SKIP_IDENTIFIERS", "dwca.identifier.file", processIdentifierFile);
			runFileStep(runner, execution, context, "identification.processing.mode", "IMPORT_IDENTIFICATION",
					"SKIP_IDENTIFICATIONS", "dwca.identification.file", processIdentificationFile);
			runFileStep(runner, execution, context, "distribution.processing.mode", "IMPORT_DISTRIBUTION",
					"SKIP_DISTRIBUTION", "dwca.distribution.file", processDistributionFile);
			runFileStep(runner, execution, context, "measurementOrFact.processing.mode", "IMPORT_MEASUREMENT_OR_FACT",
					"SKIP_MEASUREMENT_OR_FACT", "dwca.measurementOrFact.file", processMeasurementOrFactFile);
			runFileStep(runner, execution, context, "vernacularName.processing.mode", "IMPORT_VERNACULAR_NAME",
					"SKIP_VERNACULAR_NAME", "dwca.vernacularName.file", processVernacularNameFile);
			runFileStep(runner, execution, context, "typeAndSpecimen.processing.mode", "IMPORT_TYPE_AND_SPECIMEN",
					"SKIP_TYPE_AND_SPECIMEN", "dwca.typeAndSpecimen.file", processTypeAndSpecimenFile);

			runner.run(cleanupResources);
		} finally {
			runner.finish();
		}
	}

	private void runFileStep(StepRunner runner, JobExecution execution, ExecutionContext context,
			String modeKey, String defaultMode, String skipMode, String fileKey, Step step)
			throws JobExecutionException {
		if (!skipMode.equals(processingMode(execution, modeKey, defaultMode))
				&& context.containsKey(fileKey)) {
			runner.run(step);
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
		if (jobParameters.getParameter(key) != null) {
			return jobParameters.getString(key);
		}
		return defaultMode;
	}
}
