package org.powo.harvest.jobconfig;

import java.io.File;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;

import org.powo.harvest.common.StepRunner;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.batch.core.JobExecution;
import org.springframework.batch.core.JobExecutionException;
import org.springframework.batch.core.Step;
import org.springframework.batch.core.job.AbstractJob;

public class DarwinCoreArchiveCreatorJob extends AbstractJob {

	private static final Logger logger = LoggerFactory.getLogger(DarwinCoreArchiveCreatorJob.class);

	private final Map<String, Step> steps = new LinkedHashMap<>();

	private final String outputDirectory;
	private final Step createTaxonFile;
	private final Step createDescriptionFile;
	private final Step createDistributionFile;
	private final Step createVernacularNameFile;
	private final Step createIdentifierFile;
	private final Step createMeasurementOrFactFile;
	private final Step createImageFile;
	private final Step createReferenceFile;
	private final Step createTypeAndSpecimenFile;
	private final Step createMetadataFile;
	private final Step packageArchive;
	private final Step cleanupResources;

	public DarwinCoreArchiveCreatorJob(
			String outputDirectory,
			Step createTaxonFile,
			Step createDescriptionFile,
			Step createDistributionFile,
			Step createVernacularNameFile,
			Step createIdentifierFile,
			Step createMeasurementOrFactFile,
			Step createImageFile,
			Step createReferenceFile,
			Step createTypeAndSpecimenFile,
			Step createMetadataFile,
			Step packageArchive,
			Step cleanupResources) {
		super("DarwinCoreArchiveCreation");
		this.outputDirectory = outputDirectory;
		this.createTaxonFile = register(createTaxonFile);
		this.createDescriptionFile = register(createDescriptionFile);
		this.createDistributionFile = register(createDistributionFile);
		this.createVernacularNameFile = register(createVernacularNameFile);
		this.createIdentifierFile = register(createIdentifierFile);
		this.createMeasurementOrFactFile = register(createMeasurementOrFactFile);
		this.createImageFile = register(createImageFile);
		this.createReferenceFile = register(createReferenceFile);
		this.createTypeAndSpecimenFile = register(createTypeAndSpecimenFile);
		this.createMetadataFile = register(createMetadataFile);
		this.packageArchive = register(packageArchive);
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
			var jobParameters = execution.getJobParameters();

			if (jobParameters.getString("download.taxon") != null) {
				exposeParameters(execution, "download.taxon", "taxon.txt",
						"org.powo.model.Taxon", "http://rs.tdwg.org/dwc/terms/Taxon");
				runner.run(createTaxonFile);
			}
			if (jobParameters.getString("download.description") != null) {
				exposeParameters(execution, "download.description", "description.txt",
						"org.powo.model.Description", "http://rs.gbif.org/terms/1.0/Description");
				runner.run(createDescriptionFile);
			}
			if (jobParameters.getString("download.distribution") != null) {
				exposeParameters(execution, "download.distribution", "distribution.txt",
						"org.powo.model.Distribution", "http://rs.gbif.org/terms/1.0/Distribution");
				runner.run(createDistributionFile);
			}
			if (jobParameters.getString("download.vernacularName") != null) {
				exposeParameters(execution, "download.vernacularName", "vernacularName.txt",
						"org.powo.model.VernacularName", "http://rs.gbif.org/terms/1.0/VernacularName");
				runner.run(createVernacularNameFile);
			}
			if (jobParameters.getString("download.identifier") != null) {
				exposeParameters(execution, "download.identifier", "identifier.txt",
						"org.powo.model.Identifier", "http://rs.gbif.org/terms/1.0/Identifier");
				runner.run(createIdentifierFile);
			}
			if (jobParameters.getString("download.measurementOrFact") != null) {
				exposeParameters(execution, "download.measurementOrFact", "measurementOrFact.txt",
						"org.powo.model.MeasurementOrFact", "http://rs.tdwg.org/dwc/terms/MeasurementOrFact");
				runner.run(createMeasurementOrFactFile);
			}
			if (jobParameters.getString("download.image") != null) {
				exposeParameters(execution, "download.image", "image.txt",
						"org.powo.model.Image", "http://rs.gbif.org/terms/1.0/Image");
				runner.run(createImageFile);
			}
			if (jobParameters.getString("download.reference") != null) {
				exposeParameters(execution, "download.reference", "reference.txt",
						"org.powo.model.Reference", "http://rs.gbif.org/terms/1.0/Reference");
				runner.run(createReferenceFile);
			}
			if (jobParameters.getString("download.typeAndSpecimen") != null) {
				exposeParameters(execution, "download.typeAndSpecimen", "typeAndSpecimen.txt",
						"org.powo.model.TypeAndSpecimen", "http://rs.gbif.org/terms/1.0/TypesAndSpecimen");
				runner.run(createTypeAndSpecimenFile);
			}

			runner.run(createMetadataFile);
			runner.run(packageArchive);
			runner.run(cleanupResources);
		} finally {
			runner.finish();
		}
	}

	private void exposeParameters(JobExecution execution, String jobParameterName,
			String fileName, String downloadType, String extension) {
		var executionContext = execution.getExecutionContext();
		var jobParameters = execution.getJobParameters();
		logger.debug(jobParameterName + " Setting download.fields to " + jobParameters.getString(jobParameterName));
		executionContext.put("download.fields", jobParameters.getString(jobParameterName));
		var workDirectory = new File(outputDirectory, jobParameters.getString("download.file"));

		if (!workDirectory.exists()) {
			workDirectory.mkdir();
			executionContext.put("working.directory", workDirectory.getAbsolutePath());
		}

		var downloadFile = new File(workDirectory, fileName);
		executionContext.put("download.file", downloadFile.getAbsolutePath());
		executionContext.put("download.type", downloadType);
		executionContext.put("download.extension", extension);
	}
}
