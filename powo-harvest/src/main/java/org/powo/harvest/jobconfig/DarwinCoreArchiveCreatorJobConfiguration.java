package org.powo.harvest.jobconfig;

import java.util.Map;

import org.powo.api.SearchableObjectService;
import org.powo.harvest.common.MultiResourceDeletingTasklet;
import org.powo.harvest.common.SolrItemReader;
import org.powo.job.dwc.write.ArchiveMetadataWriter;
import org.powo.job.dwc.write.ArchivePackager;
import org.powo.job.dwc.write.DwcFieldExtractor;
import org.powo.job.dwc.write.DwcHeaderWriter;
import org.powo.job.dwc.write.ManyToManyWriter;
import org.powo.job.dwc.write.NullLicenseTaxonFilter;
import org.powo.job.dwc.write.OneToManyWriter;
import org.powo.model.SearchableObject;
import org.powo.model.Taxon;
import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.step.Step;
import org.springframework.batch.core.configuration.annotation.StepScope;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.infrastructure.item.ItemProcessor;
import org.springframework.batch.infrastructure.item.ItemReader;
import org.springframework.batch.infrastructure.item.ItemWriter;
import org.springframework.batch.infrastructure.item.file.FlatFileHeaderCallback;
import org.springframework.batch.infrastructure.item.file.FlatFileItemWriter;
import org.springframework.batch.infrastructure.item.file.transform.DelimitedLineAggregator;
import org.springframework.batch.infrastructure.item.file.transform.LineAggregator;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.PropertySource;
import org.springframework.core.convert.ConversionService;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.transaction.PlatformTransactionManager;

@Configuration
@PropertySource(value = "classpath:META-INF/spring/application.properties", ignoreResourceNotFound = true)
public class DarwinCoreArchiveCreatorJobConfiguration {

	@Bean
	@StepScope
	public ArchiveMetadataWriter writeMetadataTasklet(
			@Value("#{jobParameters['download.file']}") String archiveFile,
			@Value("#{jobParameters['download.taxon']}") String[] taxonFields,
			@Value("#{jobParameters['download.description']}") String[] descriptionFields,
			@Value("#{jobParameters['download.distribution']}") String[] distributionFields,
			@Value("#{jobParameters['download.measurementOrFact']}") String[] measurementOrFactFields,
			@Value("#{jobParameters['download.vernacularName']}") String[] vernacularNameFields,
			@Value("#{jobParameters['download.identifier']}") String[] identifierFields,
			@Value("#{jobParameters['download.image']}") String[] imageFields,
			@Value("#{jobParameters['download.reference']}") String[] referenceFields,
			@Value("#{jobParameters['download.typeAndSpecimen']}") String[] typeAndSpecimenFields,
			@Value("#{jobParameters['download.fieldsTerminatedBy']}") String delimiter,
			@Value("#{jobParameters['download.fieldsEnclosedBy']}") Character quoteCharacter,
			@Value("${harvester.output.directory}") String outputDirectory,
			@Value("${download.citation.string}") String citationString,
			@Value("${download.creator.email}") String creatorEmail,
			@Value("${download.creator.name}") String creatorName,
			@Value("${download.meta.description}") String description,
			@Value("${download.homepage.url}") String homepageUrl,
			@Value("${download.identifier}") String identifier,
			@Value("${download.logo.url}") String logoUrl,
			@Value("${download.publisher.email}") String publisherEmail,
			@Value("${download.publisher.name}") String publisherName,
			@Value("${download.rights}") String rights,
			@Value("${download.subject}") String subject,
			@Value("${download.title}") String title) {
		var writer = new ArchiveMetadataWriter();
		writer.setArchiveFile(archiveFile);
		writer.setTaxonFields(taxonFields);
		writer.setDescriptionFields(descriptionFields);
		writer.setDistributionFields(distributionFields);
		writer.setMeasurementOrFactFields(measurementOrFactFields);
		writer.setVernacularNameFields(vernacularNameFields);
		writer.setIdentifierFields(identifierFields);
		writer.setImageFields(imageFields);
		writer.setReferenceFields(referenceFields);
		writer.setTypeAndSpecimenFields(typeAndSpecimenFields);
		writer.setDelimiter(delimiter);
		writer.setQuoteCharacter(quoteCharacter);
		writer.setIgnoreHeaderLines(1);
		writer.setOutputDirectory(new FileSystemResource(outputDirectory));
		writer.setCitationString(citationString);
		writer.setCreatorEmail(creatorEmail);
		writer.setCreatorName(creatorName);
		writer.setDescription(description);
		writer.setHomepageUrl(homepageUrl);
		writer.setIdentifier(identifier);
		writer.setLogoUrl(logoUrl);
		writer.setPublisherEmail(publisherEmail);
		writer.setPublisherName(publisherName);
		writer.setRights(rights);
		writer.setSubject(subject);
		writer.setTitle(title);
		return writer;
	}

	@Bean
	@StepScope
	public ArchivePackager packageArchiveTasklet(
			@Value("#{jobParameters['download.file']}") String archiveFile,
			@Value("${harvester.output.directory}") String outputDirectory,
			@Value("#{jobParameters['download.description']}") String[] descriptionFields,
			@Value("#{jobParameters['download.distribution']}") String[] distributionFields,
			@Value("#{jobParameters['download.measurementOrFact']}") String[] measurementOrFactFields,
			@Value("#{jobParameters['download.vernacularName']}") String[] vernacularNameFields,
			@Value("#{jobParameters['download.identifier']}") String[] identifierFields,
			@Value("#{jobParameters['download.image']}") String[] imageFields,
			@Value("#{jobParameters['download.reference']}") String[] referenceFields,
			@Value("#{jobParameters['download.typeAndSpecimen']}") String[] typeAndSpecimenFields) {
		var packager = new ArchivePackager();
		packager.setArchiveFile(archiveFile);
		packager.setOutputDirectory(new FileSystemResource(outputDirectory));
		packager.setDescriptionFields(descriptionFields);
		packager.setDistributionFields(distributionFields);
		packager.setMeasurementOrFactFields(measurementOrFactFields);
		packager.setVernacularNameFields(vernacularNameFields);
		packager.setIdentifierFields(identifierFields);
		packager.setImageFields(imageFields);
		packager.setReferenceFields(referenceFields);
		packager.setTypeAndSpecimenFields(typeAndSpecimenFields);
		return packager;
	}

	@Bean
	@StepScope
	public OneToManyWriter downloadOneToManyFileWriter(
			@Qualifier("downloadFile") FileSystemResource resource,
			@Qualifier("lineAggregator") LineAggregator<Taxon> lineAggregator,
			@Value("#{jobExecutionContext['download.type']}") Class<?> type,
			@Qualifier("dwcHeaderWriter") FlatFileHeaderCallback headerCallback) {
		var writer = new OneToManyWriter(lineAggregator);
		writer.setResource(resource);
		writer.setType(type);
		writer.setHeaderCallback(headerCallback);
		return writer;
	}

	@Bean
	@StepScope
	public ManyToManyWriter downloadManyToManyFileWriter(
			@Qualifier("downloadFile") FileSystemResource resource,
			@Qualifier("lineAggregator") LineAggregator<Taxon> lineAggregator,
			@Value("#{jobExecutionContext['download.type']}") Class<?> type,
			@Qualifier("dwcHeaderWriter") FlatFileHeaderCallback headerCallback) {
		var writer = new ManyToManyWriter(lineAggregator);
		writer.setResource(resource);
		writer.setType(type);
		writer.setHeaderCallback(headerCallback);
		return writer;
	}

	@Bean
	@StepScope
	public SolrItemReader<SearchableObject> downloadItemsReader(
			@Qualifier("searchableObjectServiceImpl") SearchableObjectService service,
			@Value("#{jobParameters['download.limit']}") int maxItemCount,
			@Value("#{jobParameters['download.query']}") String queryString,
			@Value("#{jobParameters['download.sort']}") String sort,
			@Value("#{jobParameters['download.selectedFacets']}") String[] selectedFacets) {
		var reader = new SolrItemReader<SearchableObject>();
		reader.setService(service);
		reader.setPageSize(10);
		reader.setMaxItemCount(maxItemCount);
		reader.setQueryString(queryString);
		reader.setSort(sort);
		reader.setSelectedFacets(selectedFacets);
		return reader;
	}

	@Bean
	@StepScope
	public FlatFileItemWriter<Taxon> downloadFileWriter(
			@Qualifier("downloadFile") FileSystemResource resource,
			@Qualifier("lineAggregator") LineAggregator<Taxon> lineAggregator,
			@Qualifier("dwcHeaderWriter") FlatFileHeaderCallback headerCallback) {
		var writer = new FlatFileItemWriter<Taxon>(lineAggregator);
		writer.setResource(resource);
		writer.setHeaderCallback(headerCallback);
		return writer;
	}

	@Bean
	@StepScope
	public DwcHeaderWriter dwcHeaderWriter(
			@Value("#{jobExecutionContext['download.fields']}") String header,
			@Value("#{jobParameters['download.fieldsTerminatedBy']}") String delimiter) {
		var headerWriter = new DwcHeaderWriter();
		headerWriter.setHeader(header);
		headerWriter.setDelimiter(delimiter);
		return headerWriter;
	}

	@Bean
	@StepScope
	public FileSystemResource downloadFile(@Value("#{jobExecutionContext['download.file']}") String file) {
		return new FileSystemResource(file);
	}

	@Bean
	@StepScope
	public DelimitedLineAggregator lineAggregator(
			@Value("#{jobParameters['download.fieldsTerminatedBy']}") String delimiter,
			@Qualifier("dwcFieldExtractor") DwcFieldExtractor fieldExtractor) {
		var lineAggregator = new DelimitedLineAggregator();
		lineAggregator.setDelimiter(delimiter);
		lineAggregator.setFieldExtractor(fieldExtractor);
		return lineAggregator;
	}

	@Bean
	@StepScope
	public DwcFieldExtractor dwcFieldExtractor(
			@Value("#{jobExecutionContext['download.fields']}") String[] names,
			@Value("#{jobExecutionContext['download.extension']}") String extension,
			@Qualifier("conversionService") ConversionService conversionService,
			@Value("#{jobParameters['download.fieldsEnclosedBy']}") Character quoteCharacter) {
		var fieldExtractor = new DwcFieldExtractor();
		fieldExtractor.setNames(names);
		fieldExtractor.setExtension(extension);
		fieldExtractor.setConversionService(conversionService);
		fieldExtractor.setQuoteCharacter(quoteCharacter);
		return fieldExtractor;
	}

	@Bean
	@StepScope
	public MultiResourceDeletingTasklet workingDirectoryResourceDeletingTasklet(
			@Value("#{jobExecutionContext['working.directory']}") String workingDirectory) {
		var tasklet = new MultiResourceDeletingTasklet();
		tasklet.setResources(new Resource[] { new FileSystemResource(workingDirectory) });
		return tasklet;
	}

	private Step buildCoreFileStep(
			String name,
			JobRepository jobRepository,
			PlatformTransactionManager transactionManager,
			SolrItemReader<SearchableObject> downloadItemsReader,
			NullLicenseTaxonFilter nullLicenseTaxonFilter,
			FlatFileItemWriter<Taxon> downloadFileWriter) {
		var builder = new StepBuilder(name, jobRepository).<Object, Object>chunk(10, transactionManager);
		builder.reader((ItemReader) downloadItemsReader);
		builder.processor((ItemProcessor) nullLicenseTaxonFilter);
		builder.writer((ItemWriter) downloadFileWriter);
		return builder.build();
	}

	private Step buildOneToManyFileStep(
			String name,
			JobRepository jobRepository,
			PlatformTransactionManager transactionManager,
			SolrItemReader<SearchableObject> downloadItemsReader,
			OneToManyWriter downloadOneToManyFileWriter) {
		var builder = new StepBuilder(name, jobRepository).<Object, Object>chunk(10, transactionManager);
		builder.reader((ItemReader) downloadItemsReader);
		builder.writer((ItemWriter) downloadOneToManyFileWriter);
		return builder.build();
	}

	private Step buildManyToManyFileStep(
			String name,
			JobRepository jobRepository,
			PlatformTransactionManager transactionManager,
			SolrItemReader<SearchableObject> downloadItemsReader,
			ManyToManyWriter downloadManyToManyFileWriter) {
		var builder = new StepBuilder(name, jobRepository).<Object, Object>chunk(10, transactionManager);
		builder.reader((ItemReader) downloadItemsReader);
		builder.writer((ItemWriter) downloadManyToManyFileWriter);
		return builder.build();
	}

	@Bean
	public Step produceCoreFile(
			JobRepository jobRepository,
			PlatformTransactionManager transactionManager,
			SolrItemReader<SearchableObject> downloadItemsReader,
			NullLicenseTaxonFilter nullLicenseTaxonFilter,
			FlatFileItemWriter<Taxon> downloadFileWriter) {
		return buildCoreFileStep("produceCoreFile", jobRepository, transactionManager, downloadItemsReader,
				nullLicenseTaxonFilter, downloadFileWriter);
	}

	@Bean
	public Step produceOneToManyFile(
			JobRepository jobRepository,
			PlatformTransactionManager transactionManager,
			SolrItemReader<SearchableObject> downloadItemsReader,
			OneToManyWriter downloadOneToManyFileWriter) {
		return buildOneToManyFileStep("produceOneToManyFile", jobRepository, transactionManager, downloadItemsReader,
				downloadOneToManyFileWriter);
	}

	@Bean
	public Step produceManyToManyFile(
			JobRepository jobRepository,
			PlatformTransactionManager transactionManager,
			SolrItemReader<SearchableObject> downloadItemsReader,
			ManyToManyWriter downloadManyToManyFileWriter) {
		return buildManyToManyFileStep("produceManyToManyFile", jobRepository, transactionManager, downloadItemsReader,
				downloadManyToManyFileWriter);
	}

	@Bean
	public Step createTaxonFile(
			JobRepository jobRepository,
			PlatformTransactionManager transactionManager,
			SolrItemReader<SearchableObject> downloadItemsReader,
			NullLicenseTaxonFilter nullLicenseTaxonFilter,
			FlatFileItemWriter<Taxon> downloadFileWriter) {
		return buildCoreFileStep("createTaxonFile", jobRepository, transactionManager, downloadItemsReader,
				nullLicenseTaxonFilter, downloadFileWriter);
	}

	@Bean
	public Step createDescriptionFile(
			JobRepository jobRepository,
			PlatformTransactionManager transactionManager,
			SolrItemReader<SearchableObject> downloadItemsReader,
			OneToManyWriter downloadOneToManyFileWriter) {
		return buildOneToManyFileStep("createDescriptionFile", jobRepository, transactionManager, downloadItemsReader,
				downloadOneToManyFileWriter);
	}

	@Bean
	public Step createDistributionFile(
			JobRepository jobRepository,
			PlatformTransactionManager transactionManager,
			SolrItemReader<SearchableObject> downloadItemsReader,
			OneToManyWriter downloadOneToManyFileWriter) {
		return buildOneToManyFileStep("createDistributionFile", jobRepository, transactionManager, downloadItemsReader,
				downloadOneToManyFileWriter);
	}

	@Bean
	public Step createVernacularNameFile(
			JobRepository jobRepository,
			PlatformTransactionManager transactionManager,
			SolrItemReader<SearchableObject> downloadItemsReader,
			OneToManyWriter downloadOneToManyFileWriter) {
		return buildOneToManyFileStep("createVernacularNameFile", jobRepository, transactionManager, downloadItemsReader,
				downloadOneToManyFileWriter);
	}

	@Bean
	public Step createIdentifierFile(
			JobRepository jobRepository,
			PlatformTransactionManager transactionManager,
			SolrItemReader<SearchableObject> downloadItemsReader,
			OneToManyWriter downloadOneToManyFileWriter) {
		return buildOneToManyFileStep("createIdentifierFile", jobRepository, transactionManager, downloadItemsReader,
				downloadOneToManyFileWriter);
	}

	@Bean
	public Step createMeasurementOrFactFile(
			JobRepository jobRepository,
			PlatformTransactionManager transactionManager,
			SolrItemReader<SearchableObject> downloadItemsReader,
			OneToManyWriter downloadOneToManyFileWriter) {
		return buildOneToManyFileStep("createMeasurementOrFactFile", jobRepository, transactionManager, downloadItemsReader,
				downloadOneToManyFileWriter);
	}

	@Bean
	public Step createImageFile(
			JobRepository jobRepository,
			PlatformTransactionManager transactionManager,
			SolrItemReader<SearchableObject> downloadItemsReader,
			ManyToManyWriter downloadManyToManyFileWriter) {
		return buildManyToManyFileStep("createImageFile", jobRepository, transactionManager, downloadItemsReader,
				downloadManyToManyFileWriter);
	}

	@Bean
	public Step createReferenceFile(
			JobRepository jobRepository,
			PlatformTransactionManager transactionManager,
			SolrItemReader<SearchableObject> downloadItemsReader,
			ManyToManyWriter downloadManyToManyFileWriter) {
		return buildManyToManyFileStep("createReferenceFile", jobRepository, transactionManager, downloadItemsReader,
				downloadManyToManyFileWriter);
	}

	@Bean
	public Step createTypeAndSpecimenFile(
			JobRepository jobRepository,
			PlatformTransactionManager transactionManager,
			SolrItemReader<SearchableObject> downloadItemsReader,
			ManyToManyWriter downloadManyToManyFileWriter) {
		return buildManyToManyFileStep("createTypeAndSpecimenFile", jobRepository, transactionManager, downloadItemsReader,
				downloadManyToManyFileWriter);
	}

	@Bean
	public Step createMetadataFile(
			JobRepository jobRepository,
			PlatformTransactionManager transactionManager,
			ArchiveMetadataWriter writeMetadataTasklet) {
		return new StepBuilder("createMetadataFile", jobRepository)
				.tasklet(writeMetadataTasklet, transactionManager)
				.build();
	}

	@Bean
	public Step packageArchive(
			JobRepository jobRepository,
			PlatformTransactionManager transactionManager,
			ArchivePackager packageArchiveTasklet) {
		return new StepBuilder("packageArchive", jobRepository)
				.tasklet(packageArchiveTasklet, transactionManager)
				.build();
	}

	@Bean
	public Step cleanupResources(
			JobRepository jobRepository,
			PlatformTransactionManager transactionManager,
			MultiResourceDeletingTasklet workingDirectoryResourceDeletingTasklet) {
		return new StepBuilder("cleanupResources", jobRepository)
				.tasklet(workingDirectoryResourceDeletingTasklet, transactionManager)
				.build();
	}

	@Bean
	public Job darwinCoreArchiveCreationJob(
			JobRepository jobRepository,
			@Value("${harvester.output.directory}") String outputDirectory,
			Map<String, Step> steps) {
		var job = new DarwinCoreArchiveCreatorJob(outputDirectory, steps);
		job.setJobRepository(jobRepository);
		return job;
	}
}
