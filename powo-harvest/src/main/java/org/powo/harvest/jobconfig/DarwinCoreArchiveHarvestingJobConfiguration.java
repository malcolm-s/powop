package org.powo.harvest.jobconfig;

import java.util.Map;

import org.hibernate.SessionFactory;
import org.powo.api.DescriptionService;
import org.powo.api.DistributionService;
import org.powo.api.IdentificationService;
import org.powo.api.IdentifierService;
import org.powo.api.MeasurementOrFactService;
import org.powo.api.ReferenceService;
import org.powo.api.VernacularNameService;
import org.powo.harvest.common.ChunkPerformanceLoggingListener;
import org.powo.harvest.common.CompositeJobStatusListener;
import org.powo.harvest.common.GetResourceClient;
import org.powo.harvest.common.JobSequenceListener;
import org.powo.harvest.common.MultiResourceDeletingTasklet;
import org.powo.harvest.common.StepStatusListener;
import org.powo.job.ConfigurableProcessingModeDecider;
import org.powo.job.dwc.DwCProcessingExceptionProcessListener;
import org.powo.job.dwc.ExtensionProcessingDecider;
import org.powo.job.dwc.SetTemporaryFilenamesTasklet;
import org.powo.job.dwc.exception.DarwinCoreProcessingException;
import org.powo.job.dwc.read.ArchiveMetadataReader;
import org.powo.job.dwc.read.ArchiveUnpacker;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.Step;
import org.springframework.batch.core.configuration.annotation.JobBuilderFactory;
import org.springframework.batch.core.configuration.annotation.StepBuilderFactory;
import org.springframework.batch.core.configuration.annotation.StepScope;
import org.springframework.batch.core.job.builder.FlowBuilder;
import org.springframework.batch.core.job.flow.Flow;
import org.springframework.batch.core.step.builder.SimpleStepBuilder;
import org.springframework.batch.core.step.tasklet.MethodInvokingTaskletAdapter;
import org.springframework.batch.item.ItemProcessor;
import org.springframework.batch.item.ItemReader;
import org.springframework.batch.item.ItemWriter;
import org.springframework.batch.item.database.HibernateItemWriter;
import org.springframework.batch.item.file.BufferedReaderFactory;
import org.springframework.batch.item.file.FlatFileItemReader;
import org.springframework.batch.item.file.FlatFileParseException;
import org.springframework.batch.item.file.LineMapper;
import org.springframework.batch.item.file.mapping.DefaultLineMapper;
import org.springframework.batch.item.file.mapping.FieldSetMapper;
import org.springframework.batch.item.file.separator.DefaultRecordSeparatorPolicy;
import org.springframework.batch.item.file.separator.RecordSeparatorPolicy;
import org.springframework.batch.item.file.transform.DelimitedLineTokenizer;
import org.springframework.batch.item.file.transform.LineTokenizer;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.PropertySource;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;

@Configuration
@PropertySource(value = "classpath:META-INF/spring/application.properties", ignoreResourceNotFound = true)
public class DarwinCoreArchiveHarvestingJobConfiguration {

	private FlatFileItemReader buildReader(
			String encoding,
			int linesToSkip,
			BufferedReaderFactory bufferedReaderFactory,
			String file,
			RecordSeparatorPolicy recordSeparatorPolicy,
			LineMapper lineMapper) {
		FlatFileItemReader reader = new FlatFileItemReader();
		reader.setEncoding(encoding);
		reader.setLinesToSkip(linesToSkip);
		reader.setBufferedReaderFactory(bufferedReaderFactory);
		reader.setResource(new FileSystemResource(file));
		reader.setRecordSeparatorPolicy(recordSeparatorPolicy);
		reader.setLineMapper(lineMapper);
		return reader;
	}

	private DefaultLineMapper buildLineMapper(LineTokenizer lineTokenizer, FieldSetMapper fieldSetMapper) {
		DefaultLineMapper lineMapper = new DefaultLineMapper();
		lineMapper.setLineTokenizer(lineTokenizer);
		lineMapper.setFieldSetMapper(fieldSetMapper);
		return lineMapper;
	}

	private DelimitedLineTokenizer buildLineTokenizer(String[] names, String delimiter, Character quoteCharacter) {
		DelimitedLineTokenizer tokenizer = new DelimitedLineTokenizer();
		tokenizer.setNames(names);
		tokenizer.setDelimiter(delimiter);
		tokenizer.setQuoteCharacter(quoteCharacter);
		tokenizer.setStrict(false);
		return tokenizer;
	}

	private DefaultRecordSeparatorPolicy buildRecordSeparatorPolicy(String quoteCharacter) {
		DefaultRecordSeparatorPolicy policy = new DefaultRecordSeparatorPolicy();
		policy.setQuoteCharacter(quoteCharacter);
		return policy;
	}

	private Step buildChunkStep(
			String name,
			StepBuilderFactory stepBuilderFactory,
			FlatFileItemReader reader,
			ItemProcessor processor,
			HibernateItemWriter itemWriter,
			int skipLimit,
			Object... listeners) {
		SimpleStepBuilder builder = stepBuilderFactory.get(name)
				.chunk(100)
				.reader((ItemReader) reader)
				.processor((ItemProcessor) processor)
				.writer((ItemWriter) itemWriter)
				.faultTolerant()
				.skipLimit(skipLimit)
				.skip(DarwinCoreProcessingException.class)
				.skip(FlatFileParseException.class);
		for (Object listener : listeners) {
			builder.listener(listener);
		}
		return builder.build();
	}

	@Bean
	public SetTemporaryFilenamesTasklet setTemporaryFilenamesTasklet(
			@Value("${harvester.spool.directory}") String harvesterSpoolDirectory) {
		SetTemporaryFilenamesTasklet tasklet = new SetTemporaryFilenamesTasklet();
		tasklet.setHarvesterSpoolDirectory(harvesterSpoolDirectory);
		return tasklet;
	}

	@Bean
	@StepScope
	public MultiResourceDeletingTasklet dwcArchiveResourceDeletingTasklet(
			@Value("#{jobExecutionContext['temporary.file.name']}") String temporaryFileName,
			@Value("#{jobExecutionContext['unpack.directory.name']}") String unpackDirectoryName) {
		MultiResourceDeletingTasklet tasklet = new MultiResourceDeletingTasklet();
		tasklet.setResources(new Resource[] {
				new FileSystemResource(temporaryFileName),
				new FileSystemResource(unpackDirectoryName)
		});
		return tasklet;
	}

	@Bean
	@StepScope
	public MethodInvokingTaskletAdapter getDWCArchiveTasklet(
			@Qualifier("getResourceClient") GetResourceClient getResourceClient,
			@Value("#{jobParameters['authority.uri']}") String authorityUri,
			@Value("#{jobExecutionContext['temporary.file.name']}") String temporaryFileName,
			@Value("#{jobParameters['authority.last.harvested']}") String authorityLastHarvested) {
		MethodInvokingTaskletAdapter tasklet = new MethodInvokingTaskletAdapter();
		tasklet.setTargetObject(getResourceClient);
		tasklet.setTargetMethod("getBinaryResource");
		tasklet.setArguments(new Object[] { authorityUri, temporaryFileName, authorityLastHarvested });
		return tasklet;
	}

	@Bean
	@StepScope
	public MethodInvokingTaskletAdapter unpackDWCArchiveTasklet(
			@Qualifier("dwcArchiveUnpacker") ArchiveUnpacker dwcArchiveUnpacker,
			@Value("#{jobExecutionContext['temporary.file.name']}") String temporaryFileName,
			@Value("#{jobExecutionContext['unpack.directory.name']}") String unpackDirectoryName) {
		MethodInvokingTaskletAdapter tasklet = new MethodInvokingTaskletAdapter();
		tasklet.setTargetObject(dwcArchiveUnpacker);
		tasklet.setTargetMethod("unpackArchive");
		tasklet.setArguments(new Object[] { temporaryFileName, unpackDirectoryName });
		return tasklet;
	}

	@Bean
	public ArchiveUnpacker dwcArchiveUnpacker() {
		return new ArchiveUnpacker();
	}

	@Bean
	@StepScope
	public MethodInvokingTaskletAdapter readDWCArchiveMetadataTasklet(
			@Qualifier("dwcArchiveMetadataReader") ArchiveMetadataReader dwcArchiveMetadataReader,
			@Value("#{jobExecutionContext['unpack.directory.name']}") String unpackDirectoryName,
			@Value("#{jobParameters['authority.name']}") String authorityName,
			@Value("#{jobParameters['meta.errors.fail']}") String metaErrorsFail) {
		MethodInvokingTaskletAdapter tasklet = new MethodInvokingTaskletAdapter();
		tasklet.setTargetObject(dwcArchiveMetadataReader);
		tasklet.setTargetMethod("readMetadata");
		tasklet.setArguments(new Object[] { unpackDirectoryName, authorityName, metaErrorsFail });
		return tasklet;
	}

	@Bean
	public ArchiveMetadataReader dwcArchiveMetadataReader() {
		return new ArchiveMetadataReader();
	}

	@Bean
	public ConfigurableProcessingModeDecider taxonProcessingModeDecider() {
		ConfigurableProcessingModeDecider decider = new ConfigurableProcessingModeDecider();
		decider.setProcessingModeKey("taxon.processing.mode");
		decider.setDefaultProcessingMode("SKIP_TAXA");
		return decider;
	}

	@Bean
	public ConfigurableProcessingModeDecider descriptionProcessingModeDecider() {
		ConfigurableProcessingModeDecider decider = new ConfigurableProcessingModeDecider();
		decider.setProcessingModeKey("description.processing.mode");
		decider.setDefaultProcessingMode("IMPORT_DESCRIPTIONS");
		return decider;
	}

	@Bean
	public ExtensionProcessingDecider processDescriptionDecider() {
		ExtensionProcessingDecider decider = new ExtensionProcessingDecider();
		decider.setProcessingModeKey("dwca.description.file");
		return decider;
	}

	@Bean
	public ConfigurableProcessingModeDecider imageProcessingModeDecider() {
		ConfigurableProcessingModeDecider decider = new ConfigurableProcessingModeDecider();
		decider.setProcessingModeKey("image.processing.mode");
		decider.setDefaultProcessingMode("IMPORT_IMAGES");
		return decider;
	}

	@Bean
	public ExtensionProcessingDecider processImageDecider() {
		ExtensionProcessingDecider decider = new ExtensionProcessingDecider();
		decider.setProcessingModeKey("dwca.image.file");
		return decider;
	}

	@Bean
	public ConfigurableProcessingModeDecider termProcessingModeDecider() {
		ConfigurableProcessingModeDecider decider = new ConfigurableProcessingModeDecider();
		decider.setProcessingModeKey("term.processing.mode");
		decider.setDefaultProcessingMode("IMPORT_TERMS");
		return decider;
	}

	@Bean
	public ExtensionProcessingDecider processTermsDecider() {
		ExtensionProcessingDecider decider = new ExtensionProcessingDecider();
		decider.setProcessingModeKey("dwca.term.file");
		return decider;
	}

	@Bean
	public ConfigurableProcessingModeDecider referenceProcessingModeDecider() {
		ConfigurableProcessingModeDecider decider = new ConfigurableProcessingModeDecider();
		decider.setProcessingModeKey("reference.processing.mode");
		decider.setDefaultProcessingMode("IMPORT_REFERENCES");
		return decider;
	}

	@Bean
	public ExtensionProcessingDecider processReferenceDecider() {
		ExtensionProcessingDecider decider = new ExtensionProcessingDecider();
		decider.setProcessingModeKey("dwca.reference.file");
		return decider;
	}

	@Bean
	public ConfigurableProcessingModeDecider identifierProcessingModeDecider() {
		ConfigurableProcessingModeDecider decider = new ConfigurableProcessingModeDecider();
		decider.setProcessingModeKey("identifier.processing.mode");
		decider.setDefaultProcessingMode("IMPORT_IDENTIFIERS");
		return decider;
	}

	@Bean
	public ExtensionProcessingDecider processIdentifierDecider() {
		ExtensionProcessingDecider decider = new ExtensionProcessingDecider();
		decider.setProcessingModeKey("dwca.identifier.file");
		return decider;
	}

	@Bean
	public ConfigurableProcessingModeDecider identificationProcessingModeDecider() {
		ConfigurableProcessingModeDecider decider = new ConfigurableProcessingModeDecider();
		decider.setProcessingModeKey("identification.processing.mode");
		decider.setDefaultProcessingMode("IMPORT_IDENTIFICATION");
		return decider;
	}

	@Bean
	public ExtensionProcessingDecider processIdentificationDecider() {
		ExtensionProcessingDecider decider = new ExtensionProcessingDecider();
		decider.setProcessingModeKey("dwca.identification.file");
		return decider;
	}

	@Bean
	public ConfigurableProcessingModeDecider distributionProcessingModeDecider() {
		ConfigurableProcessingModeDecider decider = new ConfigurableProcessingModeDecider();
		decider.setProcessingModeKey("distribution.processing.mode");
		decider.setDefaultProcessingMode("IMPORT_DISTRIBUTION");
		return decider;
	}

	@Bean
	public ExtensionProcessingDecider processDistributionDecider() {
		ExtensionProcessingDecider decider = new ExtensionProcessingDecider();
		decider.setProcessingModeKey("dwca.distribution.file");
		return decider;
	}

	@Bean
	public ConfigurableProcessingModeDecider measurementOrFactProcessingModeDecider() {
		ConfigurableProcessingModeDecider decider = new ConfigurableProcessingModeDecider();
		decider.setProcessingModeKey("measurementOrFact.processing.mode");
		decider.setDefaultProcessingMode("IMPORT_MEASUREMENT_OR_FACT");
		return decider;
	}

	@Bean
	public ExtensionProcessingDecider processMeasurementOrFactDecider() {
		ExtensionProcessingDecider decider = new ExtensionProcessingDecider();
		decider.setProcessingModeKey("dwca.measurementOrFact.file");
		return decider;
	}

	@Bean
	public ConfigurableProcessingModeDecider vernacularNameProcessingModeDecider() {
		ConfigurableProcessingModeDecider decider = new ConfigurableProcessingModeDecider();
		decider.setProcessingModeKey("vernacularName.processing.mode");
		decider.setDefaultProcessingMode("IMPORT_VERNACULAR_NAME");
		return decider;
	}

	@Bean
	public ExtensionProcessingDecider processVernacularNameDecider() {
		ExtensionProcessingDecider decider = new ExtensionProcessingDecider();
		decider.setProcessingModeKey("dwca.vernacularName.file");
		return decider;
	}

	@Bean
	public ConfigurableProcessingModeDecider typeAndSpecimenProcessingModeDecider() {
		ConfigurableProcessingModeDecider decider = new ConfigurableProcessingModeDecider();
		decider.setProcessingModeKey("typeAndSpecimen.processing.mode");
		decider.setDefaultProcessingMode("IMPORT_TYPE_AND_SPECIMEN");
		return decider;
	}

	@Bean
	public ExtensionProcessingDecider processTypeAndSpecimenDecider() {
		ExtensionProcessingDecider decider = new ExtensionProcessingDecider();
		decider.setProcessingModeKey("dwca.typeAndSpecimen.file");
		return decider;
	}

	// Taxa

	@Bean
	@StepScope
	public FlatFileItemReader taxonReader(
			@Value("#{jobExecutionContext['dwca.core.encoding']}") String encoding,
			@Value("#{jobExecutionContext['dwca.core.ignoreHeaderLines']}") int linesToSkip,
			@Qualifier("bufferedReaderFactory") BufferedReaderFactory bufferedReaderFactory,
			@Value("#{jobExecutionContext['dwca.core.file']}") String file,
			@Qualifier("taxonRecordSeparatorPolicy") RecordSeparatorPolicy recordSeparatorPolicy,
			@Qualifier("taxonLineMapper") LineMapper lineMapper) {
		return buildReader(encoding, linesToSkip, bufferedReaderFactory, file, recordSeparatorPolicy, lineMapper);
	}

	@Bean
	@StepScope
	public org.powo.job.dwc.taxon.Processor taxonImportingProcessor(
			@Value("#{jobParameters['authority.name']}") String sourceName,
			@Value("#{jobParameters['skip.unmodified']}") Boolean skipUnmodified) {
		org.powo.job.dwc.taxon.Processor processor = new org.powo.job.dwc.taxon.Processor();
		processor.setSourceName(sourceName);
		processor.setSkipUnmodified(skipUnmodified);
		return processor;
	}

	@Bean
	@StepScope
	public org.powo.job.dwc.taxon.LinkingProcessor taxonLinkingProcessor(
			@Value("#{jobParameters['authority.name']}") String sourceName) {
		org.powo.job.dwc.taxon.LinkingProcessor processor = new org.powo.job.dwc.taxon.LinkingProcessor();
		processor.setSourceName(sourceName);
		return processor;
	}

	@Bean
	@StepScope
	public DefaultRecordSeparatorPolicy taxonRecordSeparatorPolicy(
			@Value("#{jobExecutionContext['dwca.core.fieldsEnclosedBy']}") String quoteCharacter) {
		return buildRecordSeparatorPolicy(quoteCharacter);
	}

	@Bean
	@StepScope
	public DefaultLineMapper taxonLineMapper(
			@Qualifier("taxonLineTokenizer") LineTokenizer lineTokenizer,
			@Qualifier("taxonFieldSetMapper") FieldSetMapper fieldSetMapper) {
		return buildLineMapper(lineTokenizer, fieldSetMapper);
	}

	@Bean
	@StepScope
	public DelimitedLineTokenizer taxonLineTokenizer(
			@Value("#{jobExecutionContext['dwca.core.fieldNames']}") String[] names,
			@Value("#{jobExecutionContext['dwca.core.fieldsTerminatedBy']}") String delimiter,
			@Value("#{jobExecutionContext['dwca.core.fieldsEnclosedBy']}") Character quoteCharacter) {
		return buildLineTokenizer(names, delimiter, quoteCharacter);
	}

	@Bean
	@StepScope
	public org.powo.job.dwc.taxon.FieldSetMapper taxonFieldSetMapper(
			@Value("#{jobExecutionContext['dwca.core.fieldNames']}") String[] fieldNames,
			@Value("#{jobExecutionContext['dwca.core.defaultValues']}") Map<String, String> defaultValues) {
		org.powo.job.dwc.taxon.FieldSetMapper mapper = new org.powo.job.dwc.taxon.FieldSetMapper();
		mapper.setFieldNames(fieldNames);
		mapper.setDefaultValues(defaultValues);
		return mapper;
	}

	// Descriptions

	@Bean
	@StepScope
	public FlatFileItemReader descriptionReader(
			@Value("#{jobExecutionContext['dwca.description.encoding']}") String encoding,
			@Value("#{jobExecutionContext['dwca.description.ignoreHeaderLines']}") int linesToSkip,
			@Qualifier("bufferedReaderFactory") BufferedReaderFactory bufferedReaderFactory,
			@Value("#{jobExecutionContext['dwca.description.file']}") String file,
			@Qualifier("descriptionRecordSeparatorPolicy") RecordSeparatorPolicy recordSeparatorPolicy,
			@Qualifier("descriptionLineMapper") LineMapper lineMapper) {
		return buildReader(encoding, linesToSkip, bufferedReaderFactory, file, recordSeparatorPolicy, lineMapper);
	}

	@Bean
	@StepScope
	public org.powo.job.dwc.description.Processor descriptionProcessor(
			@Value("#{jobParameters['skip.unmodified']}") Boolean skipUnmodified,
			@Value("#{jobParameters['authority.name']}") String sourceName,
			DescriptionService descriptionService,
			ReferenceService referenceService) {
		org.powo.job.dwc.description.Processor processor = new org.powo.job.dwc.description.Processor();
		processor.setSkipUnmodified(skipUnmodified);
		processor.setSourceName(sourceName);
		processor.setDescriptionService(descriptionService);
		processor.setReferenceService(referenceService);
		return processor;
	}

	@Bean
	@StepScope
	public DefaultRecordSeparatorPolicy descriptionRecordSeparatorPolicy(
			@Value("#{jobExecutionContext['dwca.description.fieldsEnclosedBy']}") String quoteCharacter) {
		return buildRecordSeparatorPolicy(quoteCharacter);
	}

	@Bean
	@StepScope
	public DefaultLineMapper descriptionLineMapper(
			@Qualifier("descriptionLineTokenizer") LineTokenizer lineTokenizer,
			@Qualifier("descriptionFieldSetMapper") FieldSetMapper fieldSetMapper) {
		return buildLineMapper(lineTokenizer, fieldSetMapper);
	}

	@Bean
	@StepScope
	public DelimitedLineTokenizer descriptionLineTokenizer(
			@Value("#{jobExecutionContext['dwca.description.fieldNames']}") String[] names,
			@Value("#{jobExecutionContext['dwca.description.fieldsTerminatedBy']}") String delimiter,
			@Value("#{jobExecutionContext['dwca.description.fieldsEnclosedBy']}") Character quoteCharacter) {
		return buildLineTokenizer(names, delimiter, quoteCharacter);
	}

	@Bean
	@StepScope
	public org.powo.job.dwc.description.FieldSetMapper descriptionFieldSetMapper(
			@Value("#{jobExecutionContext['dwca.description.fieldNames']}") String[] fieldNames,
			@Value("#{jobExecutionContext['dwca.description.defaultValues']}") Map<String, String> defaultValues) {
		org.powo.job.dwc.description.FieldSetMapper mapper = new org.powo.job.dwc.description.FieldSetMapper();
		mapper.setFieldNames(fieldNames);
		mapper.setDefaultValues(defaultValues);
		return mapper;
	}

	// Images

	@Bean
	@StepScope
	public FlatFileItemReader imageReader(
			@Value("#{jobExecutionContext['dwca.image.encoding']}") String encoding,
			@Value("#{jobExecutionContext['dwca.image.ignoreHeaderLines']}") int linesToSkip,
			@Qualifier("bufferedReaderFactory") BufferedReaderFactory bufferedReaderFactory,
			@Value("#{jobExecutionContext['dwca.image.file']}") String file,
			@Qualifier("imageRecordSeparatorPolicy") RecordSeparatorPolicy recordSeparatorPolicy,
			@Qualifier("imageLineMapper") LineMapper lineMapper) {
		return buildReader(encoding, linesToSkip, bufferedReaderFactory, file, recordSeparatorPolicy, lineMapper);
	}

	@Bean
	@StepScope
	public org.powo.job.dwc.image.Processor imageProcessor(
			@Value("#{jobParameters['skip.unmodified']}") Boolean skipUnmodified,
			@Value("#{jobParameters['authority.name']}") String sourceName) {
		org.powo.job.dwc.image.Processor processor = new org.powo.job.dwc.image.Processor();
		processor.setSkipUnmodified(skipUnmodified);
		processor.setSourceName(sourceName);
		return processor;
	}

	@Bean
	@StepScope
	public DefaultRecordSeparatorPolicy imageRecordSeparatorPolicy(
			@Value("#{jobExecutionContext['dwca.image.fieldsEnclosedBy']}") String quoteCharacter) {
		return buildRecordSeparatorPolicy(quoteCharacter);
	}

	@Bean
	@StepScope
	public DefaultLineMapper imageLineMapper(
			@Qualifier("imageLineTokenizer") LineTokenizer lineTokenizer,
			@Qualifier("imageFieldSetMapper") FieldSetMapper fieldSetMapper) {
		return buildLineMapper(lineTokenizer, fieldSetMapper);
	}

	@Bean
	@StepScope
	public DelimitedLineTokenizer imageLineTokenizer(
			@Value("#{jobExecutionContext['dwca.image.fieldNames']}") String[] names,
			@Value("#{jobExecutionContext['dwca.image.fieldsTerminatedBy']}") String delimiter,
			@Value("#{jobExecutionContext['dwca.image.fieldsEnclosedBy']}") Character quoteCharacter) {
		return buildLineTokenizer(names, delimiter, quoteCharacter);
	}

	@Bean
	@StepScope
	public org.powo.job.dwc.image.FieldSetMapper imageFieldSetMapper(
			@Value("#{jobExecutionContext['dwca.image.fieldNames']}") String[] fieldNames,
			@Value("#{jobParameters['prefix']}") String imageServer,
			@Value("#{jobExecutionContext['dwca.image.defaultValues']}") Map<String, String> defaultValues) {
		org.powo.job.dwc.image.FieldSetMapper mapper = new org.powo.job.dwc.image.FieldSetMapper();
		mapper.setFieldNames(fieldNames);
		mapper.setImageServer(imageServer);
		mapper.setDefaultValues(defaultValues);
		return mapper;
	}

	// Terms

	@Bean
	@StepScope
	public FlatFileItemReader termReader(
			@Value("#{jobExecutionContext['dwca.term.encoding']}") String encoding,
			@Value("#{jobExecutionContext['dwca.term.ignoreHeaderLines']}") int linesToSkip,
			@Qualifier("bufferedReaderFactory") BufferedReaderFactory bufferedReaderFactory,
			@Value("#{jobExecutionContext['dwca.term.file']}") String file,
			@Qualifier("termRecordSeparatorPolicy") RecordSeparatorPolicy recordSeparatorPolicy,
			@Qualifier("termLineMapper") LineMapper lineMapper) {
		return buildReader(encoding, linesToSkip, bufferedReaderFactory, file, recordSeparatorPolicy, lineMapper);
	}

	@Bean
	@StepScope
	public org.powo.job.dwc.concept.Processor termProcessor(
			@Value("#{jobParameters['skip.unmodified']}") Boolean skipUnmodified,
			@Value("#{jobParameters['authority.name']}") String sourceName) {
		org.powo.job.dwc.concept.Processor processor = new org.powo.job.dwc.concept.Processor();
		processor.setSkipUnmodified(skipUnmodified);
		processor.setSourceName(sourceName);
		return processor;
	}

	@Bean
	@StepScope
	public DefaultRecordSeparatorPolicy termRecordSeparatorPolicy(
			@Value("#{jobExecutionContext['dwca.term.fieldsTerminatedBy']}") String quoteCharacter) {
		return buildRecordSeparatorPolicy(quoteCharacter);
	}

	@Bean
	@StepScope
	public DefaultLineMapper termLineMapper(
			@Qualifier("termLineTokenizer") LineTokenizer lineTokenizer,
			@Qualifier("termFieldSetMapper") FieldSetMapper fieldSetMapper) {
		return buildLineMapper(lineTokenizer, fieldSetMapper);
	}

	@Bean
	@StepScope
	public DelimitedLineTokenizer termLineTokenizer(
			@Value("#{jobExecutionContext['dwca.term.fieldNames']}") String[] names,
			@Value("#{jobExecutionContext['dwca.term.fieldsTerminatedBy']}") String delimiter,
			@Value("#{jobExecutionContext['dwca.term.fieldsEnclosedBy']}") Character quoteCharacter) {
		return buildLineTokenizer(names, delimiter, quoteCharacter);
	}

	@Bean
	@StepScope
	public org.powo.job.dwc.concept.FieldSetMapper termFieldSetMapper(
			@Value("#{jobExecutionContext['dwca.term.fieldNames']}") String[] fieldNames,
			@Value("#{jobExecutionContext['dwca.term.defaultValues']}") Map<String, String> defaultValues) {
		org.powo.job.dwc.concept.FieldSetMapper mapper = new org.powo.job.dwc.concept.FieldSetMapper();
		mapper.setFieldNames(fieldNames);
		mapper.setDefaultValues(defaultValues);
		return mapper;
	}

	// References

	@Bean
	@StepScope
	public FlatFileItemReader referenceReader(
			@Value("#{jobExecutionContext['dwca.reference.encoding']}") String encoding,
			@Value("#{jobExecutionContext['dwca.reference.ignoreHeaderLines']}") int linesToSkip,
			@Qualifier("bufferedReaderFactory") BufferedReaderFactory bufferedReaderFactory,
			@Value("#{jobExecutionContext['dwca.reference.file']}") String file,
			@Qualifier("referenceRecordSeparatorPolicy") RecordSeparatorPolicy recordSeparatorPolicy,
			@Qualifier("referenceLineMapper") LineMapper lineMapper) {
		return buildReader(encoding, linesToSkip, bufferedReaderFactory, file, recordSeparatorPolicy, lineMapper);
	}

	@Bean
	@StepScope
	public org.powo.job.dwc.reference.Processor referenceProcessor(
			@Value("#{jobParameters['skip.unmodified']}") Boolean skipUnmodified,
			@Value("#{jobParameters['authority.name']}") String sourceName) {
		org.powo.job.dwc.reference.Processor processor = new org.powo.job.dwc.reference.Processor();
		processor.setSkipUnmodified(skipUnmodified);
		processor.setSourceName(sourceName);
		return processor;
	}

	@Bean
	@StepScope
	public DefaultRecordSeparatorPolicy referenceRecordSeparatorPolicy(
			@Value("#{jobExecutionContext['dwca.reference.fieldsEnclosedBy']}") String quoteCharacter) {
		return buildRecordSeparatorPolicy(quoteCharacter);
	}

	@Bean
	@StepScope
	public DefaultLineMapper referenceLineMapper(
			@Qualifier("referenceLineTokenizer") LineTokenizer lineTokenizer,
			@Qualifier("referenceFieldSetMapper") FieldSetMapper fieldSetMapper) {
		return buildLineMapper(lineTokenizer, fieldSetMapper);
	}

	@Bean
	@StepScope
	public DelimitedLineTokenizer referenceLineTokenizer(
			@Value("#{jobExecutionContext['dwca.reference.fieldNames']}") String[] names,
			@Value("#{jobExecutionContext['dwca.reference.fieldsTerminatedBy']}") String delimiter,
			@Value("#{jobExecutionContext['dwca.reference.fieldsEnclosedBy']}") Character quoteCharacter) {
		return buildLineTokenizer(names, delimiter, quoteCharacter);
	}

	@Bean
	@StepScope
	public org.powo.job.dwc.reference.FieldSetMapper referenceFieldSetMapper(
			@Value("#{jobExecutionContext['dwca.reference.fieldNames']}") String[] fieldNames,
			@Value("#{jobExecutionContext['dwca.reference.defaultValues']}") Map<String, String> defaultValues) {
		org.powo.job.dwc.reference.FieldSetMapper mapper = new org.powo.job.dwc.reference.FieldSetMapper();
		mapper.setFieldNames(fieldNames);
		mapper.setDefaultValues(defaultValues);
		return mapper;
	}

	// Identifiers

	@Bean
	@StepScope
	public FlatFileItemReader identifierReader(
			@Value("#{jobExecutionContext['dwca.identifier.encoding']}") String encoding,
			@Value("#{jobExecutionContext['dwca.identifier.ignoreHeaderLines']}") int linesToSkip,
			@Qualifier("bufferedReaderFactory") BufferedReaderFactory bufferedReaderFactory,
			@Value("#{jobExecutionContext['dwca.identifier.file']}") String file,
			@Qualifier("identifierRecordSeparatorPolicy") RecordSeparatorPolicy recordSeparatorPolicy,
			@Qualifier("identifierLineMapper") LineMapper lineMapper) {
		return buildReader(encoding, linesToSkip, bufferedReaderFactory, file, recordSeparatorPolicy, lineMapper);
	}

	@Bean
	@StepScope
	public org.powo.job.dwc.identifier.Processor identifierProcessor(
			@Value("#{jobParameters['skip.unmodified']}") Boolean skipUnmodified,
			@Value("#{jobParameters['authority.name']}") String sourceName,
			IdentifierService identifierService) {
		org.powo.job.dwc.identifier.Processor processor = new org.powo.job.dwc.identifier.Processor();
		processor.setSkipUnmodified(skipUnmodified);
		processor.setIdentifierService(identifierService);
		processor.setSourceName(sourceName);
		return processor;
	}

	@Bean
	@StepScope
	public DefaultRecordSeparatorPolicy identifierRecordSeparatorPolicy(
			@Value("#{jobExecutionContext['dwca.identifier.fieldsEnclosedBy']}") String quoteCharacter) {
		return buildRecordSeparatorPolicy(quoteCharacter);
	}

	@Bean
	@StepScope
	public DefaultLineMapper identifierLineMapper(
			@Qualifier("identifierLineTokenizer") LineTokenizer lineTokenizer,
			@Qualifier("identifierFieldSetMapper") FieldSetMapper fieldSetMapper) {
		return buildLineMapper(lineTokenizer, fieldSetMapper);
	}

	@Bean
	@StepScope
	public DelimitedLineTokenizer identifierLineTokenizer(
			@Value("#{jobExecutionContext['dwca.identifier.fieldNames']}") String[] names,
			@Value("#{jobExecutionContext['dwca.identifier.fieldsTerminatedBy']}") String delimiter,
			@Value("#{jobExecutionContext['dwca.identifier.fieldsEnclosedBy']}") Character quoteCharacter) {
		return buildLineTokenizer(names, delimiter, quoteCharacter);
	}

	@Bean
	@StepScope
	public org.powo.job.dwc.identifier.FieldSetMapper identifierFieldSetMapper(
			@Value("#{jobExecutionContext['dwca.identifier.fieldNames']}") String[] fieldNames,
			@Value("#{jobExecutionContext['dwca.identifier.defaultValues']}") Map<String, String> defaultValues) {
		org.powo.job.dwc.identifier.FieldSetMapper mapper = new org.powo.job.dwc.identifier.FieldSetMapper();
		mapper.setFieldNames(fieldNames);
		mapper.setDefaultValues(defaultValues);
		return mapper;
	}

	// Distribution

	@Bean
	@StepScope
	public FlatFileItemReader distributionReader(
			@Value("#{jobExecutionContext['dwca.distribution.encoding']}") String encoding,
			@Value("#{jobExecutionContext['dwca.distribution.ignoreHeaderLines']}") int linesToSkip,
			@Qualifier("bufferedReaderFactory") BufferedReaderFactory bufferedReaderFactory,
			@Value("#{jobExecutionContext['dwca.distribution.file']}") String file,
			@Qualifier("distributionRecordSeparatorPolicy") RecordSeparatorPolicy recordSeparatorPolicy,
			@Qualifier("distributionLineMapper") LineMapper lineMapper) {
		return buildReader(encoding, linesToSkip, bufferedReaderFactory, file, recordSeparatorPolicy, lineMapper);
	}

	@Bean
	@StepScope
	public org.powo.job.dwc.distribution.Processor distributionProcessor(
			@Value("#{jobParameters['skip.unmodified']}") Boolean skipUnmodified,
			@Value("#{jobParameters['authority.name']}") String sourceName,
			DistributionService distributionService,
			ReferenceService referenceService) {
		org.powo.job.dwc.distribution.Processor processor = new org.powo.job.dwc.distribution.Processor();
		processor.setSkipUnmodified(skipUnmodified);
		processor.setDistributionService(distributionService);
		processor.setSourceName(sourceName);
		processor.setReferenceService(referenceService);
		return processor;
	}

	@Bean
	@StepScope
	public DefaultRecordSeparatorPolicy distributionRecordSeparatorPolicy(
			@Value("#{jobExecutionContext['dwca.distribution.fieldsEnclosedBy']}") String quoteCharacter) {
		return buildRecordSeparatorPolicy(quoteCharacter);
	}

	@Bean
	@StepScope
	public DefaultLineMapper distributionLineMapper(
			@Qualifier("distributionLineTokenizer") LineTokenizer lineTokenizer,
			@Qualifier("distributionFieldSetMapper") FieldSetMapper fieldSetMapper) {
		return buildLineMapper(lineTokenizer, fieldSetMapper);
	}

	@Bean
	@StepScope
	public DelimitedLineTokenizer distributionLineTokenizer(
			@Value("#{jobExecutionContext['dwca.distribution.fieldNames']}") String[] names,
			@Value("#{jobExecutionContext['dwca.distribution.fieldsTerminatedBy']}") String delimiter,
			@Value("#{jobExecutionContext['dwca.distribution.fieldsEnclosedBy']}") Character quoteCharacter) {
		return buildLineTokenizer(names, delimiter, quoteCharacter);
	}

	@Bean
	@StepScope
	public org.powo.job.dwc.distribution.FieldSetMapper distributionFieldSetMapper(
			@Value("#{jobExecutionContext['dwca.distribution.fieldNames']}") String[] fieldNames,
			@Value("#{jobExecutionContext['dwca.distribution.defaultValues']}") Map<String, String> defaultValues) {
		org.powo.job.dwc.distribution.FieldSetMapper mapper = new org.powo.job.dwc.distribution.FieldSetMapper();
		mapper.setFieldNames(fieldNames);
		mapper.setDefaultValues(defaultValues);
		return mapper;
	}

	// MeasurementOrFact

	@Bean
	@StepScope
	public FlatFileItemReader measurementOrFactReader(
			@Value("#{jobExecutionContext['dwca.measurementOrFact.encoding']}") String encoding,
			@Value("#{jobExecutionContext['dwca.measurementOrFact.ignoreHeaderLines']}") int linesToSkip,
			@Qualifier("bufferedReaderFactory") BufferedReaderFactory bufferedReaderFactory,
			@Value("#{jobExecutionContext['dwca.measurementOrFact.file']}") String file,
			@Qualifier("measurementOrFactRecordSeparatorPolicy") RecordSeparatorPolicy recordSeparatorPolicy,
			@Qualifier("measurementOrFactLineMapper") LineMapper lineMapper) {
		return buildReader(encoding, linesToSkip, bufferedReaderFactory, file, recordSeparatorPolicy, lineMapper);
	}

	@Bean
	@StepScope
	public org.powo.job.dwc.measurementorfact.Processor measurementOrFactProcessor(
			@Value("#{jobParameters['skip.unmodified']}") Boolean skipUnmodified,
			@Value("#{jobParameters['authority.name']}") String sourceName,
			MeasurementOrFactService measurementOrFactService) {
		org.powo.job.dwc.measurementorfact.Processor processor = new org.powo.job.dwc.measurementorfact.Processor();
		processor.setSkipUnmodified(skipUnmodified);
		processor.setMeasurementOrFactService(measurementOrFactService);
		processor.setSourceName(sourceName);
		return processor;
	}

	@Bean
	@StepScope
	public DefaultRecordSeparatorPolicy measurementOrFactRecordSeparatorPolicy(
			@Value("#{jobExecutionContext['dwca.measurementOrFact.fieldsEnclosedBy']}") String quoteCharacter) {
		return buildRecordSeparatorPolicy(quoteCharacter);
	}

	@Bean
	@StepScope
	public DefaultLineMapper measurementOrFactLineMapper(
			@Qualifier("measurementOrFactLineTokenizer") LineTokenizer lineTokenizer,
			@Qualifier("measurementOrFactFieldSetMapper") FieldSetMapper fieldSetMapper) {
		return buildLineMapper(lineTokenizer, fieldSetMapper);
	}

	@Bean
	@StepScope
	public DelimitedLineTokenizer measurementOrFactLineTokenizer(
			@Value("#{jobExecutionContext['dwca.measurementOrFact.fieldNames']}") String[] names,
			@Value("#{jobExecutionContext['dwca.measurementOrFact.fieldsTerminatedBy']}") String delimiter,
			@Value("#{jobExecutionContext['dwca.measurementOrFact.fieldsEnclosedBy']}") Character quoteCharacter) {
		return buildLineTokenizer(names, delimiter, quoteCharacter);
	}

	@Bean
	@StepScope
	public org.powo.job.dwc.measurementorfact.FieldSetMapper measurementOrFactFieldSetMapper(
			@Value("#{jobExecutionContext['dwca.measurementOrFact.fieldNames']}") String[] fieldNames,
			@Value("#{jobExecutionContext['dwca.measurementOrFact.defaultValues']}") Map<String, String> defaultValues) {
		org.powo.job.dwc.measurementorfact.FieldSetMapper mapper = new org.powo.job.dwc.measurementorfact.FieldSetMapper();
		mapper.setFieldNames(fieldNames);
		mapper.setDefaultValues(defaultValues);
		return mapper;
	}

	// VernacularName

	@Bean
	@StepScope
	public FlatFileItemReader vernacularNameReader(
			@Value("#{jobExecutionContext['dwca.vernacularName.encoding']}") String encoding,
			@Value("#{jobExecutionContext['dwca.vernacularName.ignoreHeaderLines']}") int linesToSkip,
			@Qualifier("bufferedReaderFactory") BufferedReaderFactory bufferedReaderFactory,
			@Value("#{jobExecutionContext['dwca.vernacularName.file']}") String file,
			@Qualifier("vernacularNameSeparatorPolicy") RecordSeparatorPolicy recordSeparatorPolicy,
			@Qualifier("vernacularNameLineMapper") LineMapper lineMapper) {
		return buildReader(encoding, linesToSkip, bufferedReaderFactory, file, recordSeparatorPolicy, lineMapper);
	}

	@Bean
	@StepScope
	public org.powo.job.dwc.vernacularname.Processor vernacularNameProcessor(
			@Value("#{jobParameters['skip.unmodified']}") Boolean skipUnmodified,
			@Value("#{jobParameters['authority.name']}") String sourceName,
			VernacularNameService vernacularNameService) {
		org.powo.job.dwc.vernacularname.Processor processor = new org.powo.job.dwc.vernacularname.Processor();
		processor.setSkipUnmodified(skipUnmodified);
		processor.setVernacularNameService(vernacularNameService);
		processor.setSourceName(sourceName);
		return processor;
	}

	@Bean
	@StepScope
	public DefaultRecordSeparatorPolicy vernacularNameSeparatorPolicy(
			@Value("#{jobExecutionContext['dwca.vernacularName.fieldsEnclosedBy']}") String quoteCharacter) {
		return buildRecordSeparatorPolicy(quoteCharacter);
	}

	@Bean
	@StepScope
	public DefaultLineMapper vernacularNameLineMapper(
			@Qualifier("vernacularNameLineTokenizer") LineTokenizer lineTokenizer,
			@Qualifier("vernacularNameFieldSetMapper") FieldSetMapper fieldSetMapper) {
		return buildLineMapper(lineTokenizer, fieldSetMapper);
	}

	@Bean
	@StepScope
	public DelimitedLineTokenizer vernacularNameLineTokenizer(
			@Value("#{jobExecutionContext['dwca.vernacularName.fieldNames']}") String[] names,
			@Value("#{jobExecutionContext['dwca.vernacularName.fieldsTerminatedBy']}") String delimiter,
			@Value("#{jobExecutionContext['dwca.vernacularName.fieldsEnclosedBy']}") Character quoteCharacter) {
		return buildLineTokenizer(names, delimiter, quoteCharacter);
	}

	@Bean
	@StepScope
	public org.powo.job.dwc.vernacularname.FieldSetMapper vernacularNameFieldSetMapper(
			@Value("#{jobExecutionContext['dwca.vernacularName.fieldNames']}") String[] fieldNames,
			@Value("#{jobExecutionContext['dwca.vernacularName.defaultValues']}") Map<String, String> defaultValues) {
		org.powo.job.dwc.vernacularname.FieldSetMapper mapper = new org.powo.job.dwc.vernacularname.FieldSetMapper();
		mapper.setFieldNames(fieldNames);
		mapper.setDefaultValues(defaultValues);
		return mapper;
	}

	// TypeAndSpecimen

	@Bean
	@StepScope
	public FlatFileItemReader typeAndSpecimenReader(
			@Value("#{jobExecutionContext['dwca.typeAndSpecimen.encoding']}") String encoding,
			@Value("#{jobExecutionContext['dwca.typeAndSpecimen.ignoreHeaderLines']}") int linesToSkip,
			@Qualifier("bufferedReaderFactory") BufferedReaderFactory bufferedReaderFactory,
			@Value("#{jobExecutionContext['dwca.typeAndSpecimen.file']}") String file,
			@Qualifier("typeAndSpecimentSeparatorPolicy") RecordSeparatorPolicy recordSeparatorPolicy,
			@Qualifier("typeAndSpecimenLineMapper") LineMapper lineMapper) {
		return buildReader(encoding, linesToSkip, bufferedReaderFactory, file, recordSeparatorPolicy, lineMapper);
	}

	@Bean
	@StepScope
	public org.powo.job.dwc.typeandspecimen.Processor typeAndSpecimenProcessor(
			@Value("#{jobParameters['skip.unmodified']}") Boolean skipUnmodified,
			@Value("#{jobParameters['authority.name']}") String sourceName) {
		org.powo.job.dwc.typeandspecimen.Processor processor = new org.powo.job.dwc.typeandspecimen.Processor();
		processor.setSkipUnmodified(skipUnmodified);
		processor.setSourceName(sourceName);
		return processor;
	}

	@Bean
	@StepScope
	public DefaultRecordSeparatorPolicy typeAndSpecimentSeparatorPolicy(
			@Value("#{jobExecutionContext['dwca.typeAndSpecimen.fieldsEnclosedBy']}") String quoteCharacter) {
		return buildRecordSeparatorPolicy(quoteCharacter);
	}

	@Bean
	@StepScope
	public DefaultLineMapper typeAndSpecimenLineMapper(
			@Qualifier("typeAndSpecimenLineTokenizer") LineTokenizer lineTokenizer,
			@Qualifier("typeAndSpecimenFieldSetMapper") FieldSetMapper fieldSetMapper) {
		return buildLineMapper(lineTokenizer, fieldSetMapper);
	}

	@Bean
	@StepScope
	public DelimitedLineTokenizer typeAndSpecimenLineTokenizer(
			@Value("#{jobExecutionContext['dwca.typeAndSpecimen.fieldNames']}") String[] names,
			@Value("#{jobExecutionContext['dwca.typeAndSpecimen.fieldsTerminatedBy']}") String delimiter,
			@Value("#{jobExecutionContext['dwca.typeAndSpecimen.fieldsEnclosedBy']}") Character quoteCharacter) {
		return buildLineTokenizer(names, delimiter, quoteCharacter);
	}

	@Bean
	@StepScope
	public org.powo.job.dwc.typeandspecimen.FieldSetMapper typeAndSpecimenFieldSetMapper(
			@Value("#{jobExecutionContext['dwca.typeAndSpecimen.fieldNames']}") String[] fieldNames,
			@Value("#{jobExecutionContext['dwca.typeAndSpecimen.defaultValues']}") Map<String, String> defaultValues) {
		org.powo.job.dwc.typeandspecimen.FieldSetMapper mapper = new org.powo.job.dwc.typeandspecimen.FieldSetMapper();
		mapper.setFieldNames(fieldNames);
		mapper.setDefaultValues(defaultValues);
		return mapper;
	}

	// Identification

	@Bean
	@StepScope
	public FlatFileItemReader identificationReader(
			@Value("#{jobExecutionContext['dwca.identification.encoding']}") String encoding,
			@Value("#{jobExecutionContext['dwca.identification.ignoreHeaderLines']}") int linesToSkip,
			@Qualifier("bufferedReaderFactory") BufferedReaderFactory bufferedReaderFactory,
			@Value("#{jobExecutionContext['dwca.identification.file']}") String file,
			@Qualifier("identificationSeparatorPolicy") RecordSeparatorPolicy recordSeparatorPolicy,
			@Qualifier("identificationLineMapper") LineMapper lineMapper) {
		return buildReader(encoding, linesToSkip, bufferedReaderFactory, file, recordSeparatorPolicy, lineMapper);
	}

	@Bean
	@StepScope
	public org.powo.job.dwc.identification.Processor identificationProcessor(
			@Value("#{jobParameters['skip.unmodified']}") Boolean skipUnmodified,
			@Value("#{jobParameters['authority.name']}") String sourceName,
			IdentificationService identificationService) {
		org.powo.job.dwc.identification.Processor processor = new org.powo.job.dwc.identification.Processor();
		processor.setSkipUnmodified(skipUnmodified);
		processor.setIdentificationService(identificationService);
		processor.setSourceName(sourceName);
		return processor;
	}

	@Bean
	@StepScope
	public DefaultRecordSeparatorPolicy identificationSeparatorPolicy(
			@Value("#{jobExecutionContext['dwca.identification.fieldsEnclosedBy']}") String quoteCharacter) {
		return buildRecordSeparatorPolicy(quoteCharacter);
	}

	@Bean
	@StepScope
	public DefaultLineMapper identificationLineMapper(
			@Qualifier("identificationLineTokenizer") LineTokenizer lineTokenizer,
			@Qualifier("identificationFieldSetMapper") FieldSetMapper fieldSetMapper) {
		return buildLineMapper(lineTokenizer, fieldSetMapper);
	}

	@Bean
	@StepScope
	public DelimitedLineTokenizer identificationLineTokenizer(
			@Value("#{jobExecutionContext['dwca.identification.fieldNames']}") String[] names,
			@Value("#{jobExecutionContext['dwca.identification.fieldsTerminatedBy']}") String delimiter,
			@Value("#{jobExecutionContext['dwca.identification.fieldsEnclosedBy']}") Character quoteCharacter) {
		return buildLineTokenizer(names, delimiter, quoteCharacter);
	}

	@Bean
	@StepScope
	public org.powo.job.dwc.identification.FieldSetMapper identificationFieldSetMapper(
			@Value("#{jobExecutionContext['dwca.identification.fieldNames']}") String[] fieldNames,
			@Value("#{jobExecutionContext['dwca.identification.defaultValues']}") Map<String, String> defaultValues) {
		org.powo.job.dwc.identification.FieldSetMapper mapper = new org.powo.job.dwc.identification.FieldSetMapper();
		mapper.setFieldNames(fieldNames);
		mapper.setDefaultValues(defaultValues);
		return mapper;
	}

	// Writing

	@Bean
	@StepScope
	public DwCProcessingExceptionProcessListener processingExceptionProcessListener(
			@Value("#{jobParameters['authority.name']}") String sourceName) {
		DwCProcessingExceptionProcessListener listener = new DwCProcessingExceptionProcessListener();
		listener.setSourceName(sourceName);
		return listener;
	}

	@Bean
	public HibernateItemWriter itemWriter(SessionFactory sessionFactory) {
		HibernateItemWriter writer = new HibernateItemWriter();
		writer.setSessionFactory(sessionFactory);
		writer.setClearSession(true);
		return writer;
	}

	// Steps

	@Bean
	public Step setTemporaryFilenames(
			StepBuilderFactory stepBuilderFactory,
			SetTemporaryFilenamesTasklet setTemporaryFilenamesTasklet,
			StepStatusListener stepStatusListener,
			ChunkPerformanceLoggingListener chunkPerformanceLoggingListener) {
		return stepBuilderFactory.get("setTemporaryFilenames")
				.tasklet(setTemporaryFilenamesTasklet)
				.listener((Object) stepStatusListener)
				.listener((Object) chunkPerformanceLoggingListener)
				.build();
	}

	@Bean
	public Step getDWCArchive(
			StepBuilderFactory stepBuilderFactory,
			@Qualifier("getDWCArchiveTasklet") MethodInvokingTaskletAdapter getDWCArchiveTasklet,
			StepStatusListener stepStatusListener,
			ChunkPerformanceLoggingListener chunkPerformanceLoggingListener) {
		return stepBuilderFactory.get("getDWCArchive")
				.tasklet(getDWCArchiveTasklet)
				.listener((Object) stepStatusListener)
				.listener((Object) chunkPerformanceLoggingListener)
				.build();
	}

	@Bean
	public Step cleanupResourcesNotModified(
			StepBuilderFactory stepBuilderFactory,
			MultiResourceDeletingTasklet dwcArchiveResourceDeletingTasklet,
			StepStatusListener stepStatusListener,
			ChunkPerformanceLoggingListener chunkPerformanceLoggingListener) {
		return stepBuilderFactory.get("cleanupResourcesNotModified")
				.tasklet(dwcArchiveResourceDeletingTasklet)
				.listener((Object) stepStatusListener)
				.listener((Object) chunkPerformanceLoggingListener)
				.build();
	}

	@Bean
	public Step unpackDWCArchive(
			StepBuilderFactory stepBuilderFactory,
			@Qualifier("unpackDWCArchiveTasklet") MethodInvokingTaskletAdapter unpackDWCArchiveTasklet,
			StepStatusListener stepStatusListener,
			ChunkPerformanceLoggingListener chunkPerformanceLoggingListener) {
		return stepBuilderFactory.get("unpackDWCArchive")
				.tasklet(unpackDWCArchiveTasklet)
				.listener((Object) stepStatusListener)
				.listener((Object) chunkPerformanceLoggingListener)
				.build();
	}

	@Bean
	public Step readArchiveMetadata(
			StepBuilderFactory stepBuilderFactory,
			@Qualifier("readDWCArchiveMetadataTasklet") MethodInvokingTaskletAdapter readDWCArchiveMetadataTasklet,
			ArchiveMetadataReader dwcArchiveMetadataReader,
			StepStatusListener stepStatusListener,
			ChunkPerformanceLoggingListener chunkPerformanceLoggingListener) {
		return stepBuilderFactory.get("readArchiveMetadata")
				.tasklet(readDWCArchiveMetadataTasklet)
				.listener((Object) dwcArchiveMetadataReader)
				.listener((Object) stepStatusListener)
				.listener((Object) chunkPerformanceLoggingListener)
				.build();
	}

	@Bean
	public Step importCoreFile(
			StepBuilderFactory stepBuilderFactory,
			@Qualifier("taxonReader") FlatFileItemReader taxonReader,
			@Qualifier("taxonImportingProcessor") org.powo.job.dwc.taxon.Processor taxonImportingProcessor,
			HibernateItemWriter itemWriter,
			DwCProcessingExceptionProcessListener processingExceptionProcessListener,
			@Qualifier("taxonFieldSetMapper") org.powo.job.dwc.taxon.FieldSetMapper taxonFieldSetMapper,
			StepStatusListener stepStatusListener,
			ChunkPerformanceLoggingListener chunkPerformanceLoggingListener) {
		return buildChunkStep("importCoreFile", stepBuilderFactory, taxonReader, taxonImportingProcessor, itemWriter, 10000,
				processingExceptionProcessListener, taxonFieldSetMapper, taxonImportingProcessor,
				stepStatusListener, chunkPerformanceLoggingListener);
	}

	@Bean
	public Step importLinksOnly(
			StepBuilderFactory stepBuilderFactory,
			@Qualifier("taxonReader") FlatFileItemReader taxonReader,
			@Qualifier("taxonLinkingProcessor") org.powo.job.dwc.taxon.LinkingProcessor taxonLinkingProcessor,
			HibernateItemWriter itemWriter,
			DwCProcessingExceptionProcessListener processingExceptionProcessListener,
			@Qualifier("taxonFieldSetMapper") org.powo.job.dwc.taxon.FieldSetMapper taxonFieldSetMapper,
			StepStatusListener stepStatusListener,
			ChunkPerformanceLoggingListener chunkPerformanceLoggingListener) {
		return buildChunkStep("importLinksOnly", stepBuilderFactory, taxonReader, taxonLinkingProcessor, itemWriter, 10000,
				processingExceptionProcessListener, taxonFieldSetMapper,
				stepStatusListener, chunkPerformanceLoggingListener);
	}

	@Bean
	public Step processDescriptionFile(
			StepBuilderFactory stepBuilderFactory,
			@Qualifier("descriptionReader") FlatFileItemReader descriptionReader,
			@Qualifier("descriptionProcessor") org.powo.job.dwc.description.Processor descriptionProcessor,
			HibernateItemWriter itemWriter,
			@Qualifier("descriptionFieldSetMapper") org.powo.job.dwc.description.FieldSetMapper descriptionFieldSetMapper,
			DwCProcessingExceptionProcessListener processingExceptionProcessListener,
			StepStatusListener stepStatusListener,
			ChunkPerformanceLoggingListener chunkPerformanceLoggingListener) {
		return buildChunkStep("processDescriptionFile", stepBuilderFactory, descriptionReader, descriptionProcessor, itemWriter, 50000,
				descriptionFieldSetMapper, descriptionProcessor, processingExceptionProcessListener,
				stepStatusListener, chunkPerformanceLoggingListener);
	}

	@Bean
	public Step processTermFile(
			StepBuilderFactory stepBuilderFactory,
			@Qualifier("termReader") FlatFileItemReader termReader,
			@Qualifier("termProcessor") org.powo.job.dwc.concept.Processor termProcessor,
			HibernateItemWriter itemWriter,
			DwCProcessingExceptionProcessListener processingExceptionProcessListener,
			@Qualifier("termFieldSetMapper") org.powo.job.dwc.concept.FieldSetMapper termFieldSetMapper,
			StepStatusListener stepStatusListener,
			ChunkPerformanceLoggingListener chunkPerformanceLoggingListener) {
		return buildChunkStep("processTermFile", stepBuilderFactory, termReader, termProcessor, itemWriter, 10000,
				processingExceptionProcessListener, termFieldSetMapper, termProcessor,
				stepStatusListener, chunkPerformanceLoggingListener);
	}

	@Bean
	public Step processImageFile(
			StepBuilderFactory stepBuilderFactory,
			@Qualifier("imageReader") FlatFileItemReader imageReader,
			@Qualifier("imageProcessor") org.powo.job.dwc.image.Processor imageProcessor,
			HibernateItemWriter itemWriter,
			DwCProcessingExceptionProcessListener processingExceptionProcessListener,
			@Qualifier("imageFieldSetMapper") org.powo.job.dwc.image.FieldSetMapper imageFieldSetMapper,
			StepStatusListener stepStatusListener,
			ChunkPerformanceLoggingListener chunkPerformanceLoggingListener) {
		return buildChunkStep("processImageFile", stepBuilderFactory, imageReader, imageProcessor, itemWriter, 10000,
				processingExceptionProcessListener, imageFieldSetMapper, imageProcessor,
				stepStatusListener, chunkPerformanceLoggingListener);
	}

	@Bean
	public Step processReferenceFile(
			StepBuilderFactory stepBuilderFactory,
			@Qualifier("referenceReader") FlatFileItemReader referenceReader,
			@Qualifier("referenceProcessor") org.powo.job.dwc.reference.Processor referenceProcessor,
			HibernateItemWriter itemWriter,
			@Qualifier("referenceFieldSetMapper") org.powo.job.dwc.reference.FieldSetMapper referenceFieldSetMapper,
			DwCProcessingExceptionProcessListener processingExceptionProcessListener,
			StepStatusListener stepStatusListener,
			ChunkPerformanceLoggingListener chunkPerformanceLoggingListener) {
		return buildChunkStep("processReferenceFile", stepBuilderFactory, referenceReader, referenceProcessor, itemWriter, 10000,
				referenceFieldSetMapper, processingExceptionProcessListener, referenceProcessor,
				stepStatusListener, chunkPerformanceLoggingListener);
	}

	@Bean
	public Step processIdentifierFile(
			StepBuilderFactory stepBuilderFactory,
			@Qualifier("identifierReader") FlatFileItemReader identifierReader,
			@Qualifier("identifierProcessor") org.powo.job.dwc.identifier.Processor identifierProcessor,
			HibernateItemWriter itemWriter,
			@Qualifier("identifierFieldSetMapper") org.powo.job.dwc.identifier.FieldSetMapper identifierFieldSetMapper,
			DwCProcessingExceptionProcessListener processingExceptionProcessListener,
			StepStatusListener stepStatusListener,
			ChunkPerformanceLoggingListener chunkPerformanceLoggingListener) {
		return buildChunkStep("processIdentifierFile", stepBuilderFactory, identifierReader, identifierProcessor, itemWriter, 10000,
				identifierFieldSetMapper, processingExceptionProcessListener, identifierProcessor,
				stepStatusListener, chunkPerformanceLoggingListener);
	}

	@Bean
	public Step processIdentificationFile(
			StepBuilderFactory stepBuilderFactory,
			@Qualifier("identificationReader") FlatFileItemReader identificationReader,
			@Qualifier("identificationProcessor") org.powo.job.dwc.identification.Processor identificationProcessor,
			HibernateItemWriter itemWriter,
			@Qualifier("identificationFieldSetMapper") org.powo.job.dwc.identification.FieldSetMapper identificationFieldSetMapper,
			DwCProcessingExceptionProcessListener processingExceptionProcessListener,
			StepStatusListener stepStatusListener,
			ChunkPerformanceLoggingListener chunkPerformanceLoggingListener) {
		return buildChunkStep("processIdentificationFile", stepBuilderFactory, identificationReader, identificationProcessor, itemWriter, 10000,
				identificationFieldSetMapper, processingExceptionProcessListener, identificationProcessor,
				stepStatusListener, chunkPerformanceLoggingListener);
	}

	@Bean
	public Step processDistributionFile(
			StepBuilderFactory stepBuilderFactory,
			@Qualifier("distributionReader") FlatFileItemReader distributionReader,
			@Qualifier("distributionProcessor") org.powo.job.dwc.distribution.Processor distributionProcessor,
			HibernateItemWriter itemWriter,
			@Qualifier("distributionFieldSetMapper") org.powo.job.dwc.distribution.FieldSetMapper distributionFieldSetMapper,
			DwCProcessingExceptionProcessListener processingExceptionProcessListener,
			StepStatusListener stepStatusListener,
			ChunkPerformanceLoggingListener chunkPerformanceLoggingListener) {
		return buildChunkStep("processDistributionFile", stepBuilderFactory, distributionReader, distributionProcessor, itemWriter, 10000,
				distributionFieldSetMapper, processingExceptionProcessListener, distributionProcessor,
				stepStatusListener, chunkPerformanceLoggingListener);
	}

	@Bean
	public Step processMeasurementOrFactFile(
			StepBuilderFactory stepBuilderFactory,
			@Qualifier("measurementOrFactReader") FlatFileItemReader measurementOrFactReader,
			@Qualifier("measurementOrFactProcessor") org.powo.job.dwc.measurementorfact.Processor measurementOrFactProcessor,
			HibernateItemWriter itemWriter,
			@Qualifier("measurementOrFactFieldSetMapper") org.powo.job.dwc.measurementorfact.FieldSetMapper measurementOrFactFieldSetMapper,
			DwCProcessingExceptionProcessListener processingExceptionProcessListener,
			StepStatusListener stepStatusListener,
			ChunkPerformanceLoggingListener chunkPerformanceLoggingListener) {
		return buildChunkStep("processMeasurementOrFactFile", stepBuilderFactory, measurementOrFactReader, measurementOrFactProcessor, itemWriter, 10000,
				measurementOrFactFieldSetMapper, processingExceptionProcessListener, measurementOrFactProcessor,
				stepStatusListener, chunkPerformanceLoggingListener);
	}

	@Bean
	public Step processVernacularNameFile(
			StepBuilderFactory stepBuilderFactory,
			@Qualifier("vernacularNameReader") FlatFileItemReader vernacularNameReader,
			@Qualifier("vernacularNameProcessor") org.powo.job.dwc.vernacularname.Processor vernacularNameProcessor,
			HibernateItemWriter itemWriter,
			@Qualifier("vernacularNameFieldSetMapper") org.powo.job.dwc.vernacularname.FieldSetMapper vernacularNameFieldSetMapper,
			DwCProcessingExceptionProcessListener processingExceptionProcessListener,
			StepStatusListener stepStatusListener,
			ChunkPerformanceLoggingListener chunkPerformanceLoggingListener) {
		return buildChunkStep("processVernacularNameFile", stepBuilderFactory, vernacularNameReader, vernacularNameProcessor, itemWriter, 10000,
				vernacularNameFieldSetMapper, processingExceptionProcessListener, vernacularNameProcessor,
				stepStatusListener, chunkPerformanceLoggingListener);
	}

	@Bean
	public Step processTypeAndSpecimenFile(
			StepBuilderFactory stepBuilderFactory,
			@Qualifier("typeAndSpecimenReader") FlatFileItemReader typeAndSpecimenReader,
			@Qualifier("typeAndSpecimenProcessor") org.powo.job.dwc.typeandspecimen.Processor typeAndSpecimenProcessor,
			HibernateItemWriter itemWriter,
			@Qualifier("typeAndSpecimenFieldSetMapper") org.powo.job.dwc.typeandspecimen.FieldSetMapper typeAndSpecimenFieldSetMapper,
			DwCProcessingExceptionProcessListener processingExceptionProcessListener,
			StepStatusListener stepStatusListener,
			ChunkPerformanceLoggingListener chunkPerformanceLoggingListener) {
		return buildChunkStep("processTypeAndSpecimenFile", stepBuilderFactory, typeAndSpecimenReader, typeAndSpecimenProcessor, itemWriter, 10000,
				typeAndSpecimenFieldSetMapper, processingExceptionProcessListener, typeAndSpecimenProcessor,
				stepStatusListener, chunkPerformanceLoggingListener);
	}

	@Bean
	public Step cleanupResources(
			StepBuilderFactory stepBuilderFactory,
			MultiResourceDeletingTasklet dwcArchiveResourceDeletingTasklet,
			StepStatusListener stepStatusListener,
			ChunkPerformanceLoggingListener chunkPerformanceLoggingListener) {
		return stepBuilderFactory.get("cleanupResources")
				.tasklet(dwcArchiveResourceDeletingTasklet)
				.listener((Object) stepStatusListener)
				.listener((Object) chunkPerformanceLoggingListener)
				.build();
	}

	@Bean
	public Job darwinCoreArchiveHarvestingJob(
			JobBuilderFactory jobBuilderFactory,
			@Qualifier("setTemporaryFilenames") Step setTemporaryFilenames,
			@Qualifier("getDWCArchive") Step getDWCArchive,
			@Qualifier("cleanupResourcesNotModified") Step cleanupResourcesNotModified,
			@Qualifier("unpackDWCArchive") Step unpackDWCArchive,
			@Qualifier("readArchiveMetadata") Step readArchiveMetadata,
			@Qualifier("importCoreFile") Step importCoreFile,
			@Qualifier("importLinksOnly") Step importLinksOnly,
			@Qualifier("processDescriptionFile") Step processDescriptionFile,
			@Qualifier("processTermFile") Step processTermFile,
			@Qualifier("processImageFile") Step processImageFile,
			@Qualifier("processReferenceFile") Step processReferenceFile,
			@Qualifier("processIdentifierFile") Step processIdentifierFile,
			@Qualifier("processIdentificationFile") Step processIdentificationFile,
			@Qualifier("processDistributionFile") Step processDistributionFile,
			@Qualifier("processMeasurementOrFactFile") Step processMeasurementOrFactFile,
			@Qualifier("processVernacularNameFile") Step processVernacularNameFile,
			@Qualifier("processTypeAndSpecimenFile") Step processTypeAndSpecimenFile,
			@Qualifier("cleanupResources") Step cleanupResources,
			@Qualifier("taxonProcessingModeDecider") ConfigurableProcessingModeDecider taxonProcessingModeDecider,
			@Qualifier("descriptionProcessingModeDecider") ConfigurableProcessingModeDecider descriptionProcessingModeDecider,
			@Qualifier("processDescriptionDecider") ExtensionProcessingDecider processDescriptionDecider,
			@Qualifier("imageProcessingModeDecider") ConfigurableProcessingModeDecider imageProcessingModeDecider,
			@Qualifier("processImageDecider") ExtensionProcessingDecider processImageDecider,
			@Qualifier("termProcessingModeDecider") ConfigurableProcessingModeDecider termProcessingModeDecider,
			@Qualifier("processTermsDecider") ExtensionProcessingDecider processTermsDecider,
			@Qualifier("referenceProcessingModeDecider") ConfigurableProcessingModeDecider referenceProcessingModeDecider,
			@Qualifier("processReferenceDecider") ExtensionProcessingDecider processReferenceDecider,
			@Qualifier("identifierProcessingModeDecider") ConfigurableProcessingModeDecider identifierProcessingModeDecider,
			@Qualifier("processIdentifierDecider") ExtensionProcessingDecider processIdentifierDecider,
			@Qualifier("identificationProcessingModeDecider") ConfigurableProcessingModeDecider identificationProcessingModeDecider,
			@Qualifier("processIdentificationDecider") ExtensionProcessingDecider processIdentificationDecider,
			@Qualifier("distributionProcessingModeDecider") ConfigurableProcessingModeDecider distributionProcessingModeDecider,
			@Qualifier("processDistributionDecider") ExtensionProcessingDecider processDistributionDecider,
			@Qualifier("measurementOrFactProcessingModeDecider") ConfigurableProcessingModeDecider measurementOrFactProcessingModeDecider,
			@Qualifier("processMeasurementOrFactDecider") ExtensionProcessingDecider processMeasurementOrFactDecider,
			@Qualifier("vernacularNameProcessingModeDecider") ConfigurableProcessingModeDecider vernacularNameProcessingModeDecider,
			@Qualifier("processVernacularNameDecider") ExtensionProcessingDecider processVernacularNameDecider,
			@Qualifier("typeAndSpecimenProcessingModeDecider") ConfigurableProcessingModeDecider typeAndSpecimenProcessingModeDecider,
			@Qualifier("processTypeAndSpecimenDecider") ExtensionProcessingDecider processTypeAndSpecimenDecider,
			CompositeJobStatusListener compositeJobListener,
			JobSequenceListener jobSequenceListener) {
		FlowBuilder<Flow> builder = new FlowBuilder<>("DarwinCoreArchiveHarvesting");
		builder.start(setTemporaryFilenames);
		builder.from(setTemporaryFilenames).on("COMPLETED").to(getDWCArchive);
		builder.from(getDWCArchive).on("NOT_MODIFIED").to(cleanupResourcesNotModified);
		builder.from(getDWCArchive).on("COMPLETED").to(unpackDWCArchive);
		builder.from(cleanupResourcesNotModified).on("COMPLETED").end("NOT_MODIFIED");
		builder.from(unpackDWCArchive).on("COMPLETED").to(readArchiveMetadata);
		builder.from(readArchiveMetadata).on("COMPLETED").to(taxonProcessingModeDecider);
		builder.from(taxonProcessingModeDecider).on("IMPORT_NAMES").to(importCoreFile);
		builder.from(taxonProcessingModeDecider).on("IMPORT_TAXONOMY").to(importLinksOnly);
		builder.from(taxonProcessingModeDecider).on("*").to(descriptionProcessingModeDecider);
		builder.from(importCoreFile).on("COMPLETED").to(descriptionProcessingModeDecider);
		builder.from(importLinksOnly).on("COMPLETED").to(descriptionProcessingModeDecider);
		builder.from(descriptionProcessingModeDecider).on("SKIP_DESCRIPTIONS").to(termProcessingModeDecider);
		builder.from(descriptionProcessingModeDecider).on("*").to(processDescriptionDecider);
		builder.from(processDescriptionDecider).on("true").to(processDescriptionFile);
		builder.from(processDescriptionDecider).on("false").to(termProcessingModeDecider);
		builder.from(processDescriptionFile).on("COMPLETED").to(termProcessingModeDecider);
		builder.from(termProcessingModeDecider).on("IMPORT_TERMS").to(processTermsDecider);
		builder.from(termProcessingModeDecider).on("SKIP_TERMS").to(imageProcessingModeDecider);
		builder.from(processTermsDecider).on("true").to(processTermFile);
		builder.from(processTermsDecider).on("false").to(imageProcessingModeDecider);
		builder.from(processTermFile).on("COMPLETED").to(imageProcessingModeDecider);
		builder.from(imageProcessingModeDecider).on("SKIP_IMAGES").to(referenceProcessingModeDecider);
		builder.from(imageProcessingModeDecider).on("*").to(processImageDecider);
		builder.from(processImageDecider).on("true").to(processImageFile);
		builder.from(processImageDecider).on("false").to(referenceProcessingModeDecider);
		builder.from(processImageFile).on("COMPLETED").to(referenceProcessingModeDecider);
		builder.from(referenceProcessingModeDecider).on("SKIP_REFERENCES").to(identifierProcessingModeDecider);
		builder.from(referenceProcessingModeDecider).on("*").to(processReferenceDecider);
		builder.from(processReferenceDecider).on("true").to(processReferenceFile);
		builder.from(processReferenceDecider).on("false").to(identifierProcessingModeDecider);
		builder.from(processReferenceFile).on("COMPLETED").to(identifierProcessingModeDecider);
		builder.from(identifierProcessingModeDecider).on("SKIP_IDENTIFIERS").to(identificationProcessingModeDecider);
		builder.from(identifierProcessingModeDecider).on("*").to(processIdentifierDecider);
		builder.from(processIdentifierDecider).on("true").to(processIdentifierFile);
		builder.from(processIdentifierDecider).on("false").to(identificationProcessingModeDecider);
		builder.from(processIdentifierFile).on("COMPLETED").to(identificationProcessingModeDecider);
		builder.from(identificationProcessingModeDecider).on("SKIP_IDENTIFICATIONS").to(distributionProcessingModeDecider);
		builder.from(identificationProcessingModeDecider).on("*").to(processIdentificationDecider);
		builder.from(processIdentificationDecider).on("true").to(processIdentificationFile);
		builder.from(processIdentificationDecider).on("false").to(distributionProcessingModeDecider);
		builder.from(processIdentificationFile).on("COMPLETED").to(distributionProcessingModeDecider);
		builder.from(distributionProcessingModeDecider).on("SKIP_DISTRIBUTION").to(measurementOrFactProcessingModeDecider);
		builder.from(distributionProcessingModeDecider).on("*").to(processDistributionDecider);
		builder.from(processDistributionDecider).on("true").to(processDistributionFile);
		builder.from(processDistributionDecider).on("false").to(measurementOrFactProcessingModeDecider);
		builder.from(processDistributionFile).on("COMPLETED").to(measurementOrFactProcessingModeDecider);
		builder.from(measurementOrFactProcessingModeDecider).on("SKIP_MEASUREMENT_OR_FACT").to(vernacularNameProcessingModeDecider);
		builder.from(measurementOrFactProcessingModeDecider).on("*").to(processMeasurementOrFactDecider);
		builder.from(processMeasurementOrFactDecider).on("true").to(processMeasurementOrFactFile);
		builder.from(processMeasurementOrFactDecider).on("false").to(vernacularNameProcessingModeDecider);
		builder.from(processMeasurementOrFactFile).on("COMPLETED").to(vernacularNameProcessingModeDecider);
		builder.from(vernacularNameProcessingModeDecider).on("SKIP_VERNACULAR_NAME").to(typeAndSpecimenProcessingModeDecider);
		builder.from(vernacularNameProcessingModeDecider).on("*").to(processVernacularNameDecider);
		builder.from(processVernacularNameDecider).on("true").to(processVernacularNameFile);
		builder.from(processVernacularNameDecider).on("false").to(typeAndSpecimenProcessingModeDecider);
		builder.from(processVernacularNameFile).on("COMPLETED").to(typeAndSpecimenProcessingModeDecider);
		builder.from(typeAndSpecimenProcessingModeDecider).on("*").to(processTypeAndSpecimenDecider);
		builder.from(processTypeAndSpecimenDecider).on("true").to(processTypeAndSpecimenFile);
		builder.from(processTypeAndSpecimenDecider).on("false").to(cleanupResources);
		builder.from(processTypeAndSpecimenFile).on("COMPLETED").to(cleanupResources);
		builder.from(cleanupResources).on("COMPLETED").end();
		Flow flow = builder.build();
		return jobBuilderFactory.get("DarwinCoreArchiveHarvesting")
				.start(flow)
				.end()
				.listener(compositeJobListener)
				.listener(jobSequenceListener)
				.build();
	}
}
