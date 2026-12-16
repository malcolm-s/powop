package org.powo.harvest.jobconfig;

import org.powo.api.SearchableObjectService;
import org.powo.harvest.common.JobStatusListener;
import org.powo.harvest.common.MultiResourceDeletingTasklet;
import org.powo.harvest.common.SolrItemReader;
import org.powo.harvest.common.StepStatusListener;
import org.powo.job.dwc.write.ArchiveMetadataWriter;
import org.powo.job.dwc.write.ArchivePackager;
import org.powo.job.dwc.write.DwcFieldExtractor;
import org.powo.job.dwc.write.DwcHeaderWriter;
import org.powo.job.dwc.write.ExposeParametersDecider;
import org.powo.job.dwc.write.ManyToManyWriter;
import org.powo.job.dwc.write.NullLicenseTaxonFilter;
import org.powo.job.dwc.write.OneToManyWriter;
import org.powo.model.SearchableObject;
import org.powo.model.Taxon;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.Step;
import org.springframework.batch.core.configuration.annotation.JobBuilderFactory;
import org.springframework.batch.core.configuration.annotation.StepBuilderFactory;
import org.springframework.batch.core.configuration.annotation.StepScope;
import org.springframework.batch.core.job.builder.FlowBuilder;
import org.springframework.batch.core.job.flow.Flow;
import org.springframework.batch.core.step.builder.SimpleStepBuilder;
import org.springframework.batch.item.ItemProcessor;
import org.springframework.batch.item.ItemReader;
import org.springframework.batch.item.ItemWriter;
import org.springframework.batch.item.file.FlatFileHeaderCallback;
import org.springframework.batch.item.file.FlatFileItemWriter;
import org.springframework.batch.item.file.transform.DelimitedLineAggregator;
import org.springframework.batch.item.file.transform.LineAggregator;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.PropertySource;
import org.springframework.core.convert.ConversionService;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;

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
		ArchiveMetadataWriter writer = new ArchiveMetadataWriter();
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
		ArchivePackager packager = new ArchivePackager();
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

	private ExposeParametersDecider exposeParametersDecider(String jobParameterName, String outputDirectory) {
		ExposeParametersDecider decider = new ExposeParametersDecider();
		decider.setJobParameterName(jobParameterName);
		decider.setOutputDirectory(new FileSystemResource(outputDirectory));
		return decider;
	}

	@Bean
	public ExposeParametersDecider produceTaxonFileDecider(@Value("${harvester.output.directory}") String outputDirectory) {
		return exposeParametersDecider("download.taxon", outputDirectory);
	}

	@Bean
	public ExposeParametersDecider produceDescriptionFileDecider(@Value("${harvester.output.directory}") String outputDirectory) {
		return exposeParametersDecider("download.description", outputDirectory);
	}

	@Bean
	public ExposeParametersDecider produceDistributionFileDecider(@Value("${harvester.output.directory}") String outputDirectory) {
		return exposeParametersDecider("download.distribution", outputDirectory);
	}

	@Bean
	public ExposeParametersDecider produceVernacularNameFileDecider(@Value("${harvester.output.directory}") String outputDirectory) {
		return exposeParametersDecider("download.vernacularName", outputDirectory);
	}

	@Bean
	public ExposeParametersDecider produceIdentifierFileDecider(@Value("${harvester.output.directory}") String outputDirectory) {
		return exposeParametersDecider("download.identifier", outputDirectory);
	}

	@Bean
	public ExposeParametersDecider produceMeasurementOrFactFileDecider(@Value("${harvester.output.directory}") String outputDirectory) {
		return exposeParametersDecider("download.measurementOrFact", outputDirectory);
	}

	@Bean
	public ExposeParametersDecider produceReferenceFileDecider(@Value("${harvester.output.directory}") String outputDirectory) {
		return exposeParametersDecider("download.reference", outputDirectory);
	}

	@Bean
	public ExposeParametersDecider produceImageFileDecider(@Value("${harvester.output.directory}") String outputDirectory) {
		return exposeParametersDecider("download.image", outputDirectory);
	}

	@Bean
	public ExposeParametersDecider produceTypeAndSpecimenFileDecider(@Value("${harvester.output.directory}") String outputDirectory) {
		return exposeParametersDecider("download.typeAndSpecimen", outputDirectory);
	}

	@Bean
	@StepScope
	public OneToManyWriter downloadOneToManyFileWriter(
			@Qualifier("downloadFile") Resource resource,
			@Qualifier("lineAggregator") LineAggregator<Taxon> lineAggregator,
			@Value("#{jobExecutionContext['download.type']}") Class<?> type,
			@Qualifier("dwcHeaderWriter") FlatFileHeaderCallback headerCallback) {
		OneToManyWriter writer = new OneToManyWriter();
		writer.setResource(resource);
		writer.setLineAggregator(lineAggregator);
		writer.setType(type);
		writer.setHeaderCallback(headerCallback);
		return writer;
	}

	@Bean
	@StepScope
	public ManyToManyWriter downloadManyToManyFileWriter(
			@Qualifier("downloadFile") Resource resource,
			@Qualifier("lineAggregator") LineAggregator<Taxon> lineAggregator,
			@Value("#{jobExecutionContext['download.type']}") Class<?> type,
			@Qualifier("dwcHeaderWriter") FlatFileHeaderCallback headerCallback) {
		ManyToManyWriter writer = new ManyToManyWriter();
		writer.setResource(resource);
		writer.setLineAggregator(lineAggregator);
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
		SolrItemReader<SearchableObject> reader = new SolrItemReader<>();
		reader.setService(service);
		reader.setPageSize(10);
		reader.setMaxItemCount(maxItemCount);
		reader.setQueryString(queryString);
		reader.setSort(sort);
		reader.setSelectedFacets(selectedFacets);
		return reader;
	}

	@Bean
	public NullLicenseTaxonFilter nullLicenseTaxonFilter() {
		return new NullLicenseTaxonFilter();
	}

	@Bean
	@StepScope
	public FlatFileItemWriter<Taxon> downloadFileWriter(
			@Qualifier("downloadFile") Resource resource,
			@Qualifier("lineAggregator") LineAggregator<Taxon> lineAggregator,
			@Qualifier("dwcHeaderWriter") FlatFileHeaderCallback headerCallback) {
		FlatFileItemWriter<Taxon> writer = new FlatFileItemWriter<>();
		writer.setResource(resource);
		writer.setLineAggregator(lineAggregator);
		writer.setHeaderCallback(headerCallback);
		return writer;
	}

	@Bean
	@StepScope
	public DwcHeaderWriter dwcHeaderWriter(
			@Value("#{jobExecutionContext['download.fields']}") String header,
			@Value("#{jobParameters['download.fieldsTerminatedBy']}") String delimiter) {
		DwcHeaderWriter headerWriter = new DwcHeaderWriter();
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
		DelimitedLineAggregator lineAggregator = new DelimitedLineAggregator();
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
		DwcFieldExtractor fieldExtractor = new DwcFieldExtractor();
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
		MultiResourceDeletingTasklet tasklet = new MultiResourceDeletingTasklet();
		tasklet.setResources(new Resource[] { new FileSystemResource(workingDirectory) });
		return tasklet;
	}

	private Step buildCoreFileStep(
			String name,
			StepBuilderFactory stepBuilderFactory,
			SolrItemReader<SearchableObject> downloadItemsReader,
			NullLicenseTaxonFilter nullLicenseTaxonFilter,
			FlatFileItemWriter<Taxon> downloadFileWriter,
			StepStatusListener stepStatusListener) {
		SimpleStepBuilder<Object, Object> builder = stepBuilderFactory.get(name).<Object, Object>chunk(10);
		builder.reader((ItemReader) downloadItemsReader);
		builder.processor((ItemProcessor) nullLicenseTaxonFilter);
		builder.writer((ItemWriter) downloadFileWriter);
		builder.listener((Object) stepStatusListener);
		return builder.build();
	}

	private Step buildOneToManyFileStep(
			String name,
			StepBuilderFactory stepBuilderFactory,
			SolrItemReader<SearchableObject> downloadItemsReader,
			OneToManyWriter downloadOneToManyFileWriter,
			StepStatusListener stepStatusListener) {
		SimpleStepBuilder<Object, Object> builder = stepBuilderFactory.get(name).<Object, Object>chunk(10);
		builder.reader((ItemReader) downloadItemsReader);
		builder.writer((ItemWriter) downloadOneToManyFileWriter);
		builder.listener((Object) stepStatusListener);
		return builder.build();
	}

	private Step buildManyToManyFileStep(
			String name,
			StepBuilderFactory stepBuilderFactory,
			SolrItemReader<SearchableObject> downloadItemsReader,
			ManyToManyWriter downloadManyToManyFileWriter,
			StepStatusListener stepStatusListener) {
		SimpleStepBuilder<Object, Object> builder = stepBuilderFactory.get(name).<Object, Object>chunk(10);
		builder.reader((ItemReader) downloadItemsReader);
		builder.writer((ItemWriter) downloadManyToManyFileWriter);
		builder.listener((Object) stepStatusListener);
		return builder.build();
	}

	@Bean
	public Step produceCoreFile(
			StepBuilderFactory stepBuilderFactory,
			SolrItemReader<SearchableObject> downloadItemsReader,
			NullLicenseTaxonFilter nullLicenseTaxonFilter,
			FlatFileItemWriter<Taxon> downloadFileWriter,
			StepStatusListener stepStatusListener) {
		return buildCoreFileStep("produceCoreFile", stepBuilderFactory, downloadItemsReader,
				nullLicenseTaxonFilter, downloadFileWriter, stepStatusListener);
	}

	@Bean
	public Step produceOneToManyFile(
			StepBuilderFactory stepBuilderFactory,
			SolrItemReader<SearchableObject> downloadItemsReader,
			OneToManyWriter downloadOneToManyFileWriter,
			StepStatusListener stepStatusListener) {
		return buildOneToManyFileStep("produceOneToManyFile", stepBuilderFactory, downloadItemsReader,
				downloadOneToManyFileWriter, stepStatusListener);
	}

	@Bean
	public Step produceManyToManyFile(
			StepBuilderFactory stepBuilderFactory,
			SolrItemReader<SearchableObject> downloadItemsReader,
			ManyToManyWriter downloadManyToManyFileWriter,
			StepStatusListener stepStatusListener) {
		return buildManyToManyFileStep("produceManyToManyFile", stepBuilderFactory, downloadItemsReader,
				downloadManyToManyFileWriter, stepStatusListener);
	}

	@Bean
	public Step createTaxonFile(
			StepBuilderFactory stepBuilderFactory,
			SolrItemReader<SearchableObject> downloadItemsReader,
			NullLicenseTaxonFilter nullLicenseTaxonFilter,
			FlatFileItemWriter<Taxon> downloadFileWriter,
			StepStatusListener stepStatusListener) {
		return buildCoreFileStep("createTaxonFile", stepBuilderFactory, downloadItemsReader,
				nullLicenseTaxonFilter, downloadFileWriter, stepStatusListener);
	}

	@Bean
	public Step createDescriptionFile(
			StepBuilderFactory stepBuilderFactory,
			SolrItemReader<SearchableObject> downloadItemsReader,
			OneToManyWriter downloadOneToManyFileWriter,
			StepStatusListener stepStatusListener) {
		return buildOneToManyFileStep("createDescriptionFile", stepBuilderFactory, downloadItemsReader,
				downloadOneToManyFileWriter, stepStatusListener);
	}

	@Bean
	public Step createDistributionFile(
			StepBuilderFactory stepBuilderFactory,
			SolrItemReader<SearchableObject> downloadItemsReader,
			OneToManyWriter downloadOneToManyFileWriter,
			StepStatusListener stepStatusListener) {
		return buildOneToManyFileStep("createDistributionFile", stepBuilderFactory, downloadItemsReader,
				downloadOneToManyFileWriter, stepStatusListener);
	}

	@Bean
	public Step createVernacularNameFile(
			StepBuilderFactory stepBuilderFactory,
			SolrItemReader<SearchableObject> downloadItemsReader,
			OneToManyWriter downloadOneToManyFileWriter,
			StepStatusListener stepStatusListener) {
		return buildOneToManyFileStep("createVernacularNameFile", stepBuilderFactory, downloadItemsReader,
				downloadOneToManyFileWriter, stepStatusListener);
	}

	@Bean
	public Step createIdentifierFile(
			StepBuilderFactory stepBuilderFactory,
			SolrItemReader<SearchableObject> downloadItemsReader,
			OneToManyWriter downloadOneToManyFileWriter,
			StepStatusListener stepStatusListener) {
		return buildOneToManyFileStep("createIdentifierFile", stepBuilderFactory, downloadItemsReader,
				downloadOneToManyFileWriter, stepStatusListener);
	}

	@Bean
	public Step createMeasurementOrFactFile(
			StepBuilderFactory stepBuilderFactory,
			SolrItemReader<SearchableObject> downloadItemsReader,
			OneToManyWriter downloadOneToManyFileWriter,
			StepStatusListener stepStatusListener) {
		return buildOneToManyFileStep("createMeasurementOrFactFile", stepBuilderFactory, downloadItemsReader,
				downloadOneToManyFileWriter, stepStatusListener);
	}

	@Bean
	public Step createImageFile(
			StepBuilderFactory stepBuilderFactory,
			SolrItemReader<SearchableObject> downloadItemsReader,
			ManyToManyWriter downloadManyToManyFileWriter,
			StepStatusListener stepStatusListener) {
		return buildManyToManyFileStep("createImageFile", stepBuilderFactory, downloadItemsReader,
				downloadManyToManyFileWriter, stepStatusListener);
	}

	@Bean
	public Step createReferenceFile(
			StepBuilderFactory stepBuilderFactory,
			SolrItemReader<SearchableObject> downloadItemsReader,
			ManyToManyWriter downloadManyToManyFileWriter,
			StepStatusListener stepStatusListener) {
		return buildManyToManyFileStep("createReferenceFile", stepBuilderFactory, downloadItemsReader,
				downloadManyToManyFileWriter, stepStatusListener);
	}

	@Bean
	public Step createTypeAndSpecimenFile(
			StepBuilderFactory stepBuilderFactory,
			SolrItemReader<SearchableObject> downloadItemsReader,
			ManyToManyWriter downloadManyToManyFileWriter,
			StepStatusListener stepStatusListener) {
		return buildManyToManyFileStep("createTypeAndSpecimenFile", stepBuilderFactory, downloadItemsReader,
				downloadManyToManyFileWriter, stepStatusListener);
	}

	@Bean
	public Step createMetadataFile(
			StepBuilderFactory stepBuilderFactory,
			ArchiveMetadataWriter writeMetadataTasklet) {
		return stepBuilderFactory.get("createMetadataFile")
				.tasklet(writeMetadataTasklet)
				.build();
	}

	@Bean
	public Step packageArchive(
			StepBuilderFactory stepBuilderFactory,
			ArchivePackager packageArchiveTasklet) {
		return stepBuilderFactory.get("packageArchive")
				.tasklet(packageArchiveTasklet)
				.build();
	}

	@Bean
	public Step cleanupResources(
			StepBuilderFactory stepBuilderFactory,
			MultiResourceDeletingTasklet workingDirectoryResourceDeletingTasklet,
			StepStatusListener stepStatusListener) {
		return stepBuilderFactory.get("cleanupResources")
				.tasklet(workingDirectoryResourceDeletingTasklet)
				.listener(stepStatusListener)
				.build();
	}

	@Bean
	public Job darwinCoreArchiveCreationJob(
			JobBuilderFactory jobBuilderFactory,
			@Qualifier("produceTaxonFileDecider") ExposeParametersDecider produceTaxonFileDecider,
			@Qualifier("produceDescriptionFileDecider") ExposeParametersDecider produceDescriptionFileDecider,
			@Qualifier("produceDistributionFileDecider") ExposeParametersDecider produceDistributionFileDecider,
			@Qualifier("produceVernacularNameFileDecider") ExposeParametersDecider produceVernacularNameFileDecider,
			@Qualifier("produceIdentifierFileDecider") ExposeParametersDecider produceIdentifierFileDecider,
			@Qualifier("produceMeasurementOrFactFileDecider") ExposeParametersDecider produceMeasurementOrFactFileDecider,
			@Qualifier("produceImageFileDecider") ExposeParametersDecider produceImageFileDecider,
			@Qualifier("produceReferenceFileDecider") ExposeParametersDecider produceReferenceFileDecider,
			@Qualifier("produceTypeAndSpecimenFileDecider") ExposeParametersDecider produceTypeAndSpecimenFileDecider,
			@Qualifier("createTaxonFile") Step createTaxonFile,
			@Qualifier("createDescriptionFile") Step createDescriptionFile,
			@Qualifier("createDistributionFile") Step createDistributionFile,
			@Qualifier("createVernacularNameFile") Step createVernacularNameFile,
			@Qualifier("createIdentifierFile") Step createIdentifierFile,
			@Qualifier("createMeasurementOrFactFile") Step createMeasurementOrFactFile,
			@Qualifier("createImageFile") Step createImageFile,
			@Qualifier("createReferenceFile") Step createReferenceFile,
			@Qualifier("createTypeAndSpecimenFile") Step createTypeAndSpecimenFile,
			@Qualifier("createMetadataFile") Step createMetadataFile,
			@Qualifier("packageArchive") Step packageArchive,
			@Qualifier("cleanupResources") Step cleanupResources,
			JobStatusListener jobStatusListener) {
		FlowBuilder<Flow> builder = new FlowBuilder<>("DarwinCoreArchiveCreation");
		builder.start(produceTaxonFileDecider);
		builder.from(produceTaxonFileDecider).on("true").to(createTaxonFile);
		builder.from(produceTaxonFileDecider).on("false").to(produceDescriptionFileDecider);
		builder.from(createTaxonFile).on("COMPLETED").to(produceDescriptionFileDecider);
		builder.from(produceDescriptionFileDecider).on("true").to(createDescriptionFile);
		builder.from(produceDescriptionFileDecider).on("false").to(produceDistributionFileDecider);
		builder.from(createDescriptionFile).on("COMPLETED").to(produceDistributionFileDecider);
		builder.from(produceDistributionFileDecider).on("true").to(createDistributionFile);
		builder.from(produceDistributionFileDecider).on("false").to(produceVernacularNameFileDecider);
		builder.from(createDistributionFile).on("COMPLETED").to(produceVernacularNameFileDecider);
		builder.from(produceVernacularNameFileDecider).on("true").to(createVernacularNameFile);
		builder.from(produceVernacularNameFileDecider).on("false").to(produceIdentifierFileDecider);
		builder.from(createVernacularNameFile).on("COMPLETED").to(produceIdentifierFileDecider);
		builder.from(produceIdentifierFileDecider).on("true").to(createIdentifierFile);
		builder.from(produceIdentifierFileDecider).on("false").to(produceMeasurementOrFactFileDecider);
		builder.from(createIdentifierFile).on("COMPLETED").to(produceMeasurementOrFactFileDecider);
		builder.from(produceMeasurementOrFactFileDecider).on("true").to(createMeasurementOrFactFile);
		builder.from(produceMeasurementOrFactFileDecider).on("false").to(produceImageFileDecider);
		builder.from(createMeasurementOrFactFile).on("COMPLETED").to(produceImageFileDecider);
		builder.from(produceImageFileDecider).on("true").to(createImageFile);
		builder.from(produceImageFileDecider).on("false").to(produceReferenceFileDecider);
		builder.from(createImageFile).on("COMPLETED").to(produceReferenceFileDecider);
		builder.from(produceReferenceFileDecider).on("true").to(createReferenceFile);
		builder.from(produceReferenceFileDecider).on("false").to(produceTypeAndSpecimenFileDecider);
		builder.from(createReferenceFile).on("COMPLETED").to(produceTypeAndSpecimenFileDecider);
		builder.from(produceTypeAndSpecimenFileDecider).on("true").to(createTypeAndSpecimenFile);
		builder.from(produceTypeAndSpecimenFileDecider).on("false").to(createMetadataFile);
		builder.from(createTypeAndSpecimenFile).on("COMPLETED").to(createMetadataFile);
		builder.from(createMetadataFile).on("COMPLETED").to(packageArchive);
		builder.from(packageArchive).on("COMPLETED").to(cleanupResources);
		builder.from(cleanupResources).on("COMPLETED").end();
		Flow flow = builder.build();
		return jobBuilderFactory.get("DarwinCoreArchiveCreation")
				.start(flow)
				.end()
				.listener(jobStatusListener)
				.build();
	}
}
