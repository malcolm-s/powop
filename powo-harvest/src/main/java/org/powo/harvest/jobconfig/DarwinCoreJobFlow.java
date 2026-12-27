package org.powo.harvest.jobconfig;

import org.powo.harvest.common.HarvestRunListener;
import org.powo.job.dwc.DeleteHarvestFilesTasklet;
import org.powo.job.dwc.DownloadArchiveTasklet;
import org.powo.job.dwc.ReadArchiveMetadataTasklet;
import org.powo.job.dwc.SetTemporaryFilenamesTasklet;
import org.powo.job.dwc.UnpackArchiveTasklet;
import org.powo.job.dwc.pipeline.ImportStepFactory;
import org.powo.job.dwc.pipeline.TaxonModeDecider;
import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.job.builder.FlowBuilder;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.job.flow.Flow;
import org.springframework.batch.core.repository.JobRepository;

/**
 * Builds the standard Spring Batch flow for Darwin Core harvesting.
 */
public final class DarwinCoreJobFlow {

	private final JobRepository jobRepository;

	private final ImportStepFactory stepFactory;

	private final SetTemporaryFilenamesTasklet setTemporaryFilenamesTasklet;

	private final DownloadArchiveTasklet downloadArchiveTasklet;

	private final UnpackArchiveTasklet unpackArchiveTasklet;

	private final ReadArchiveMetadataTasklet readArchiveMetadataTasklet;

	private final DeleteHarvestFilesTasklet deleteHarvestFilesTasklet;

	private final HarvestRunListener harvestRunListener;

	public DarwinCoreJobFlow(JobRepository jobRepository, ImportStepFactory stepFactory,
			SetTemporaryFilenamesTasklet setTemporaryFilenamesTasklet,
			DownloadArchiveTasklet downloadArchiveTasklet, UnpackArchiveTasklet unpackArchiveTasklet,
			ReadArchiveMetadataTasklet readArchiveMetadataTasklet,
			DeleteHarvestFilesTasklet deleteHarvestFilesTasklet, HarvestRunListener harvestRunListener) {
		this.jobRepository = jobRepository;
		this.stepFactory = stepFactory;
		this.setTemporaryFilenamesTasklet = setTemporaryFilenamesTasklet;
		this.downloadArchiveTasklet = downloadArchiveTasklet;
		this.unpackArchiveTasklet = unpackArchiveTasklet;
		this.readArchiveMetadataTasklet = readArchiveMetadataTasklet;
		this.deleteHarvestFilesTasklet = deleteHarvestFilesTasklet;
		this.harvestRunListener = harvestRunListener;
	}

	public Job build() {
		var setTemporaryFilenames = stepFactory.taskletStep("setTemporaryFilenames",
				setTemporaryFilenamesTasklet);
		var getDWCArchive = stepFactory.taskletStep("getDWCArchive", downloadArchiveTasklet);
		var cleanupResourcesNotModified = stepFactory.taskletStep("cleanupResourcesNotModified",
				deleteHarvestFilesTasklet);
		var unpackDWCArchive = stepFactory.taskletStep("unpackDWCArchive", unpackArchiveTasklet);
		var readArchiveMetadata = stepFactory.taskletStep("readArchiveMetadata",
				readArchiveMetadataTasklet);
		var cleanupResources = stepFactory.taskletStep("cleanupResources", deleteHarvestFilesTasklet);

		var importCoreFile = stepFactory.step("importCoreFile");
		var importLinksOnly = stepFactory.step("importLinksOnly");
		var linkTaxonAuthorities = stepFactory.step("linkTaxonAuthorities");
		var taxonDecider = new TaxonModeDecider();
		var extensionFlow = extensionFlow(cleanupResources, linkTaxonAuthorities);

		var flow = new FlowBuilder<Flow>("darwinCoreArchiveHarvestingFlow")
				.start(setTemporaryFilenames)
				.next(getDWCArchive)
				.on("NOT_MODIFIED").to(cleanupResourcesNotModified)
				.from(cleanupResourcesNotModified).on("COMPLETED").end("NOT_MODIFIED")
				.from(getDWCArchive).on("*").to(unpackDWCArchive)
				.next(readArchiveMetadata)
				.next(taxonDecider)
				.on("IMPORT_NAMES").to(importCoreFile)
				.from(taxonDecider).on("IMPORT_TAXONOMY").to(importLinksOnly)
				.from(taxonDecider).on("*").to(extensionFlow)
				.from(importCoreFile).on("*").to(extensionFlow)
				.from(importLinksOnly).on("*").to(extensionFlow)
				.from(extensionFlow).on("*").end()
				.end();

		return new JobBuilder("DarwinCoreArchiveHarvesting", jobRepository)
				.listener(harvestRunListener)
				.start(flow)
				.end()
				.build();
	}

	private Flow extensionFlow(org.springframework.batch.core.step.Step cleanupResources,
			org.springframework.batch.core.step.Step linkTaxonAuthorities) {
		var extensionSteps = stepFactory.extensionSteps();
		var first = extensionSteps.isEmpty() ? linkTaxonAuthorities : extensionSteps.get(0);
		var builder = new FlowBuilder<Flow>("extensionImportFlow").start(first);
		if (!extensionSteps.isEmpty()) {
			for (var step : extensionSteps.subList(1, extensionSteps.size())) {
				builder.next(step);
			}
		}
		return builder.next(linkTaxonAuthorities).next(cleanupResources).end();
	}

}
