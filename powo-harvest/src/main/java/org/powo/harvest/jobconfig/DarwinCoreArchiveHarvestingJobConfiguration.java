package org.powo.harvest.jobconfig;

import java.util.List;

import jakarta.persistence.EntityManagerFactory;
import jakarta.validation.Validator;

import org.powo.harvest.common.ChunkPerformanceLoggingListener;
import org.powo.harvest.common.HarvestRunListener;
import org.powo.job.dwc.DeleteHarvestFilesTasklet;
import org.powo.job.dwc.DownloadArchiveTasklet;
import org.powo.job.dwc.DwCProcessingExceptionProcessListener;
import org.powo.job.dwc.ReadArchiveMetadataTasklet;
import org.powo.job.dwc.SetTemporaryFilenamesTasklet;
import org.powo.job.dwc.UnpackArchiveTasklet;
import org.powo.job.dwc.pipeline.DwcaItemReader;
import org.powo.job.dwc.pipeline.ImportDefinition;
import org.powo.job.dwc.pipeline.ImportDefinitions;
import org.powo.job.dwc.pipeline.ImportProcessor;
import org.powo.job.dwc.pipeline.ImportSession;
import org.powo.job.dwc.pipeline.ImportStepFactory;
import org.powo.job.dwc.pipeline.ImportStepListeners;
import org.powo.persistence.repository.ImageRepository;
import org.powo.persistence.repository.OrganisationRepository;
import org.powo.persistence.repository.ReferenceRepository;
import org.powo.persistence.repository.ResourceRepository;
import org.powo.persistence.repository.TaxonRepository;
import org.springframework.batch.core.configuration.annotation.StepScope;
import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.StepExecution;
import org.springframework.batch.infrastructure.item.ItemWriter;
import org.springframework.batch.infrastructure.item.database.JpaItemWriter;
import org.springframework.batch.infrastructure.item.file.BufferedReaderFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.PropertySource;
import org.springframework.core.convert.ConversionService;
import org.springframework.transaction.PlatformTransactionManager;

@Configuration
@PropertySource(value = "classpath:META-INF/spring/application.properties", ignoreResourceNotFound = true)
@Import({ TaxonImportDefinitionsConfiguration.class, OwnedImportDefinitionsConfiguration.class,
		NonOwnedImportDefinitionsConfiguration.class })
public class DarwinCoreArchiveHarvestingJobConfiguration {

	@Bean
	@StepScope
	public ImportSession importSession(@Value("#{stepExecution}") StepExecution stepExecution,
			OrganisationRepository organisations,
			ResourceRepository resources, TaxonRepository taxa, ReferenceRepository references,
			ImageRepository images, Validator validator) {
		return new ImportSession(stepExecution, organisations, resources, taxa, references, images, validator);
	}

	@Bean
	@StepScope
	public DwcaItemReader dwcaItemReader(@Value("#{stepExecution}") StepExecution stepExecution,
			ImportDefinitions definitions,
			BufferedReaderFactory bufferedReaderFactory, ConversionService conversionService) {
		return DwcaItemReader.create(definitions.forStep(stepExecution.getStepName()),
				stepExecution.getJobExecution(), bufferedReaderFactory, conversionService);
	}

	@Bean
	@StepScope
	public ImportProcessor dwcaItemProcessor(@Value("#{stepExecution}") StepExecution stepExecution,
			ImportDefinitions definitions,
			ImportSession session) {
		return definitions.processorFor(stepExecution.getStepName(), session);
	}

	@Bean
	public ImportDefinitions importDefinitions(List<ImportDefinition<?>> definitions) {
		return new ImportDefinitions(definitions);
	}

	@Bean
	public ImportStepListeners importStepListeners(DwCProcessingExceptionProcessListener exceptionListener,
			ChunkPerformanceLoggingListener performanceListener) {
		return new ImportStepListeners(exceptionListener, performanceListener);
	}

	@Bean
	public ItemWriter<org.powo.model.BaseData> itemWriter(
			@Qualifier("entityManagerFactory") EntityManagerFactory entityManagerFactory) {
		var writer = new JpaItemWriter<org.powo.model.BaseData>(entityManagerFactory);
		writer.setUsePersist(false);
		writer.setClearPersistenceContext(true);
		return writer;
	}

	@Bean
	public ImportStepFactory importStepFactory(JobRepository jobRepository,
			PlatformTransactionManager transactionManager, ImportDefinitions definitions,
			ImportSession session, DwcaItemReader reader, ImportProcessor processor,
			ItemWriter<org.powo.model.BaseData> itemWriter, ImportStepListeners listeners) {
		return new ImportStepFactory(jobRepository, transactionManager, definitions, session, reader,
				processor, itemWriter, listeners);
	}

	@Bean
	public DarwinCoreJobFlow darwinCoreJobFlow(JobRepository jobRepository, ImportStepFactory stepFactory,
			SetTemporaryFilenamesTasklet setTemporaryFilenamesTasklet,
			DownloadArchiveTasklet downloadArchiveTasklet, UnpackArchiveTasklet unpackArchiveTasklet,
			ReadArchiveMetadataTasklet readArchiveMetadataTasklet,
			DeleteHarvestFilesTasklet deleteHarvestFilesTasklet, HarvestRunListener harvestRunListener) {
		return new DarwinCoreJobFlow(jobRepository, stepFactory, setTemporaryFilenamesTasklet,
				downloadArchiveTasklet, unpackArchiveTasklet, readArchiveMetadataTasklet,
				deleteHarvestFilesTasklet, harvestRunListener);
	}

	@Bean
	public Job darwinCoreArchiveHarvestingJob(DarwinCoreJobFlow flow) {
		return flow.build();
	}

}
