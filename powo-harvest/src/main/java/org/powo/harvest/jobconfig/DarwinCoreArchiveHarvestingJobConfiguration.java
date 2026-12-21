package org.powo.harvest.jobconfig;

import java.util.Map;

import org.hibernate.SessionFactory;
import org.powo.harvest.common.ChunkPerformanceLoggingListener;
import org.powo.harvest.common.HibernateSessionItemWriter;
import org.powo.harvest.common.GetResourceClient;
import org.powo.harvest.common.HarvestRunListener;
import org.powo.harvest.common.MultiResourceDeletingTasklet;
import org.powo.job.dwc.DwCProcessingExceptionProcessListener;
import org.powo.job.dwc.SetTemporaryFilenamesTasklet;
import org.powo.job.dwc.exception.DarwinCoreProcessingException;
import org.powo.job.dwc.read.ArchiveMetadataReader;
import org.powo.job.dwc.read.ArchiveUnpacker;
import org.springframework.batch.core.listener.ChunkListener;
import org.springframework.batch.core.listener.ItemProcessListener;
import org.springframework.batch.core.listener.ItemReadListener;
import org.springframework.batch.core.listener.ItemWriteListener;
import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.step.Step;
import org.springframework.batch.core.listener.StepExecutionListener;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.core.configuration.annotation.StepScope;
import org.springframework.batch.core.step.tasklet.MethodInvokingTaskletAdapter;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.infrastructure.item.ItemProcessor;
import org.springframework.batch.infrastructure.item.ItemReader;
import org.springframework.batch.infrastructure.item.ItemWriter;
import org.springframework.batch.infrastructure.item.file.BufferedReaderFactory;
import org.springframework.batch.infrastructure.item.file.FlatFileItemReader;
import org.springframework.batch.infrastructure.item.file.FlatFileParseException;
import org.springframework.batch.infrastructure.item.file.LineMapper;
import org.springframework.batch.infrastructure.item.file.mapping.DefaultLineMapper;
import org.springframework.batch.infrastructure.item.file.mapping.FieldSetMapper;
import org.springframework.batch.infrastructure.item.file.separator.DefaultRecordSeparatorPolicy;
import org.springframework.batch.infrastructure.item.file.separator.RecordSeparatorPolicy;
import org.springframework.batch.infrastructure.item.file.transform.DelimitedLineTokenizer;
import org.springframework.batch.infrastructure.item.file.transform.LineTokenizer;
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
public class DarwinCoreArchiveHarvestingJobConfiguration {

	private FlatFileItemReader buildReader(
			String encoding,
			int linesToSkip,
			BufferedReaderFactory bufferedReaderFactory,
			String file,
			RecordSeparatorPolicy recordSeparatorPolicy,
			LineMapper lineMapper) {
		var reader = new FlatFileItemReader(lineMapper);
		reader.setEncoding(encoding);
		reader.setLinesToSkip(linesToSkip);
		reader.setBufferedReaderFactory(bufferedReaderFactory);
		reader.setResource(new FileSystemResource(file));
		reader.setRecordSeparatorPolicy(recordSeparatorPolicy);
		return reader;
	}

	private DefaultLineMapper buildLineMapper(LineTokenizer lineTokenizer, FieldSetMapper fieldSetMapper) {
		var lineMapper = new DefaultLineMapper();
		lineMapper.setLineTokenizer(lineTokenizer);
		lineMapper.setFieldSetMapper(fieldSetMapper);
		return lineMapper;
	}

	private DelimitedLineTokenizer buildLineTokenizer(String[] names, String delimiter, Character quoteCharacter) {
		var tokenizer = new DelimitedLineTokenizer();
		tokenizer.setNames(names);
		tokenizer.setDelimiter(delimiter);
		tokenizer.setQuoteCharacter(quoteCharacter);
		tokenizer.setStrict(false);
		return tokenizer;
	}

	private DefaultRecordSeparatorPolicy buildRecordSeparatorPolicy(String quoteCharacter) {
		var policy = new DefaultRecordSeparatorPolicy();
		policy.setQuoteCharacter(quoteCharacter);
		return policy;
	}

	@SuppressWarnings({ "rawtypes", "unchecked" })
	private Step buildChunkStep(
			String name,
			JobRepository jobRepository,
			PlatformTransactionManager transactionManager,
			FlatFileItemReader reader,
			ItemProcessor processor,
			HibernateSessionItemWriter itemWriter,
			int skipLimit,
			Object... listeners) {
		var builder = new StepBuilder(name, jobRepository)
				.<Object, Object>chunk(100, transactionManager)
				.reader((ItemReader) reader)
				.processor((ItemProcessor) processor)
				.writer((ItemWriter) itemWriter)
				.faultTolerant()
				.skipLimit(skipLimit)
				.skip(DarwinCoreProcessingException.class)
				.skip(FlatFileParseException.class);
		for (var listener : listeners) {
			if (listener instanceof StepExecutionListener stepListener) {
				builder.listener(stepListener);
			}
			if (listener instanceof ChunkListener chunkListener) {
				builder.listener(chunkListener);
			}
			if (listener instanceof ItemReadListener readListener) {
				builder.listener(readListener);
			}
			if (listener instanceof ItemProcessListener processListener) {
				builder.listener(processListener);
			}
			if (listener instanceof ItemWriteListener writeListener) {
				builder.listener(writeListener);
			}
		}
		return builder.build();
	}


	@Bean @StepScope
	public MultiResourceDeletingTasklet dwcArchiveResourceDeletingTasklet(
			@Value("#{jobExecutionContext['temporary.file.name']}") String temporaryFileName,
			@Value("#{jobExecutionContext['unpack.directory.name']}") String unpackDirectoryName) {
		var tasklet = new MultiResourceDeletingTasklet();
		tasklet.setResources(new Resource[] {
				new FileSystemResource(temporaryFileName),
				new FileSystemResource(unpackDirectoryName)
		});
		return tasklet;
	}

	@Bean @StepScope
	public MethodInvokingTaskletAdapter getDWCArchiveTasklet(
			@Qualifier("getResourceClient") GetResourceClient getResourceClient,
			@Value("#{jobParameters['authority.uri']}") String authorityUri,
			@Value("#{jobExecutionContext['temporary.file.name']}") String temporaryFileName,
			@Value("#{jobParameters['authority.last.harvested']}") String authorityLastHarvested) {
		var tasklet = new MethodInvokingTaskletAdapter();
		tasklet.setTargetObject(getResourceClient);
		tasklet.setTargetMethod("getBinaryResource");
		tasklet.setArguments(new Object[] { authorityUri, temporaryFileName, authorityLastHarvested });
		return tasklet;
	}

	@Bean @StepScope
	public MethodInvokingTaskletAdapter unpackDWCArchiveTasklet(
			@Qualifier("dwcArchiveUnpacker") ArchiveUnpacker dwcArchiveUnpacker,
			@Value("#{jobExecutionContext['temporary.file.name']}") String temporaryFileName,
			@Value("#{jobExecutionContext['unpack.directory.name']}") String unpackDirectoryName) {
		var tasklet = new MethodInvokingTaskletAdapter();
		tasklet.setTargetObject(dwcArchiveUnpacker);
		tasklet.setTargetMethod("unpackArchive");
		tasklet.setArguments(new Object[] { temporaryFileName, unpackDirectoryName });
		return tasklet;
	}


	@Bean @StepScope
	public MethodInvokingTaskletAdapter readDWCArchiveMetadataTasklet(
			@Qualifier("dwcArchiveMetadataReader") ArchiveMetadataReader dwcArchiveMetadataReader,
			@Value("#{jobExecutionContext['unpack.directory.name']}") String unpackDirectoryName,
			@Value("#{jobParameters['authority.name']}") String authorityName,
			@Value("#{jobParameters['meta.errors.fail']}") String metaErrorsFail) {
		var tasklet = new MethodInvokingTaskletAdapter();
		tasklet.setTargetObject(dwcArchiveMetadataReader);
		tasklet.setTargetMethod("readMetadata");
		tasklet.setArguments(new Object[] { unpackDirectoryName, authorityName, metaErrorsFail });
		return tasklet;
	}


	// Taxa

	@Bean @StepScope
	public FlatFileItemReader taxonReader(
			@Value("#{jobExecutionContext['dwca.core.encoding']}") String encoding,
			@Value("#{jobExecutionContext['dwca.core.ignoreHeaderLines']}") int linesToSkip,
			@Qualifier("bufferedReaderFactory") BufferedReaderFactory bufferedReaderFactory,
			@Value("#{jobExecutionContext['dwca.core.file']}") String file,
			@Qualifier("taxonRecordSeparatorPolicy") RecordSeparatorPolicy recordSeparatorPolicy,
			@Qualifier("taxonLineMapper") LineMapper lineMapper) {
		return buildReader(encoding, linesToSkip, bufferedReaderFactory, file, recordSeparatorPolicy, lineMapper);
	}



	@Bean @StepScope
	public DefaultRecordSeparatorPolicy taxonRecordSeparatorPolicy(
			@Value("#{jobExecutionContext['dwca.core.fieldsEnclosedBy']}") String quoteCharacter) {
		return buildRecordSeparatorPolicy(quoteCharacter);
	}

	@Bean @StepScope
	public DefaultLineMapper taxonLineMapper(
			@Qualifier("taxonLineTokenizer") LineTokenizer lineTokenizer,
			@Qualifier("taxonFieldSetMapper") FieldSetMapper fieldSetMapper) {
		return buildLineMapper(lineTokenizer, fieldSetMapper);
	}

	@Bean @StepScope
	public DelimitedLineTokenizer taxonLineTokenizer(
			@Value("#{jobExecutionContext['dwca.core.fieldNames']}") String[] names,
			@Value("#{jobExecutionContext['dwca.core.fieldsTerminatedBy']}") String delimiter,
			@Value("#{jobExecutionContext['dwca.core.fieldsEnclosedBy']}") Character quoteCharacter) {
		return buildLineTokenizer(names, delimiter, quoteCharacter);
	}

	@Bean @StepScope
	public org.powo.job.dwc.taxon.FieldSetMapper taxonFieldSetMapper(
			@Value("#{jobExecutionContext['dwca.core.fieldNames']}") String[] fieldNames,
			@Value("#{jobExecutionContext['dwca.core.defaultValues']}") Map<String, String> defaultValues,
			@Qualifier("conversionService") ConversionService conversionService) {
		var mapper = new org.powo.job.dwc.taxon.FieldSetMapper(conversionService);
		mapper.setFieldNames(fieldNames);
		mapper.setDefaultValues(defaultValues);
		return mapper;
	}

	// Descriptions

	@Bean @StepScope
	public FlatFileItemReader descriptionReader(
			@Value("#{jobExecutionContext['dwca.description.encoding']}") String encoding,
			@Value("#{jobExecutionContext['dwca.description.ignoreHeaderLines']}") int linesToSkip,
			@Qualifier("bufferedReaderFactory") BufferedReaderFactory bufferedReaderFactory,
			@Value("#{jobExecutionContext['dwca.description.file']}") String file,
			@Qualifier("descriptionRecordSeparatorPolicy") RecordSeparatorPolicy recordSeparatorPolicy,
			@Qualifier("descriptionLineMapper") LineMapper lineMapper) {
		return buildReader(encoding, linesToSkip, bufferedReaderFactory, file, recordSeparatorPolicy, lineMapper);
	}


	@Bean @StepScope
	public DefaultRecordSeparatorPolicy descriptionRecordSeparatorPolicy(
			@Value("#{jobExecutionContext['dwca.description.fieldsEnclosedBy']}") String quoteCharacter) {
		return buildRecordSeparatorPolicy(quoteCharacter);
	}

	@Bean @StepScope
	public DefaultLineMapper descriptionLineMapper(
			@Qualifier("descriptionLineTokenizer") LineTokenizer lineTokenizer,
			@Qualifier("descriptionFieldSetMapper") FieldSetMapper fieldSetMapper) {
		return buildLineMapper(lineTokenizer, fieldSetMapper);
	}

	@Bean @StepScope
	public DelimitedLineTokenizer descriptionLineTokenizer(
			@Value("#{jobExecutionContext['dwca.description.fieldNames']}") String[] names,
			@Value("#{jobExecutionContext['dwca.description.fieldsTerminatedBy']}") String delimiter,
			@Value("#{jobExecutionContext['dwca.description.fieldsEnclosedBy']}") Character quoteCharacter) {
		return buildLineTokenizer(names, delimiter, quoteCharacter);
	}

	@Bean @StepScope
	public org.powo.job.dwc.description.FieldSetMapper descriptionFieldSetMapper(
			@Value("#{jobExecutionContext['dwca.description.fieldNames']}") String[] fieldNames,
			@Value("#{jobExecutionContext['dwca.description.defaultValues']}") Map<String, String> defaultValues,
			@Qualifier("conversionService") ConversionService conversionService) {
		var mapper = new org.powo.job.dwc.description.FieldSetMapper(conversionService);
		mapper.setFieldNames(fieldNames);
		mapper.setDefaultValues(defaultValues);
		return mapper;
	}

	// Images

	@Bean @StepScope
	public FlatFileItemReader imageReader(
			@Value("#{jobExecutionContext['dwca.image.encoding']}") String encoding,
			@Value("#{jobExecutionContext['dwca.image.ignoreHeaderLines']}") int linesToSkip,
			@Qualifier("bufferedReaderFactory") BufferedReaderFactory bufferedReaderFactory,
			@Value("#{jobExecutionContext['dwca.image.file']}") String file,
			@Qualifier("imageRecordSeparatorPolicy") RecordSeparatorPolicy recordSeparatorPolicy,
			@Qualifier("imageLineMapper") LineMapper lineMapper) {
		return buildReader(encoding, linesToSkip, bufferedReaderFactory, file, recordSeparatorPolicy, lineMapper);
	}


	@Bean @StepScope
	public DefaultRecordSeparatorPolicy imageRecordSeparatorPolicy(
			@Value("#{jobExecutionContext['dwca.image.fieldsEnclosedBy']}") String quoteCharacter) {
		return buildRecordSeparatorPolicy(quoteCharacter);
	}

	@Bean @StepScope
	public DefaultLineMapper imageLineMapper(
			@Qualifier("imageLineTokenizer") LineTokenizer lineTokenizer,
			@Qualifier("imageFieldSetMapper") FieldSetMapper fieldSetMapper) {
		return buildLineMapper(lineTokenizer, fieldSetMapper);
	}

	@Bean @StepScope
	public DelimitedLineTokenizer imageLineTokenizer(
			@Value("#{jobExecutionContext['dwca.image.fieldNames']}") String[] names,
			@Value("#{jobExecutionContext['dwca.image.fieldsTerminatedBy']}") String delimiter,
			@Value("#{jobExecutionContext['dwca.image.fieldsEnclosedBy']}") Character quoteCharacter) {
		return buildLineTokenizer(names, delimiter, quoteCharacter);
	}

	@Bean @StepScope
	public org.powo.job.dwc.image.FieldSetMapper imageFieldSetMapper(
			@Value("#{jobExecutionContext['dwca.image.fieldNames']}") String[] fieldNames,
			@Value("#{jobParameters['prefix']}") String imageServer,
			@Value("#{jobExecutionContext['dwca.image.defaultValues']}") Map<String, String> defaultValues,
			@Qualifier("conversionService") ConversionService conversionService) {
		var mapper = new org.powo.job.dwc.image.FieldSetMapper(conversionService);
		mapper.setFieldNames(fieldNames);
		mapper.setImageServer(imageServer);
		mapper.setDefaultValues(defaultValues);
		return mapper;
	}

	// Terms

	@Bean @StepScope
	public FlatFileItemReader termReader(
			@Value("#{jobExecutionContext['dwca.term.encoding']}") String encoding,
			@Value("#{jobExecutionContext['dwca.term.ignoreHeaderLines']}") int linesToSkip,
			@Qualifier("bufferedReaderFactory") BufferedReaderFactory bufferedReaderFactory,
			@Value("#{jobExecutionContext['dwca.term.file']}") String file,
			@Qualifier("termRecordSeparatorPolicy") RecordSeparatorPolicy recordSeparatorPolicy,
			@Qualifier("termLineMapper") LineMapper lineMapper) {
		return buildReader(encoding, linesToSkip, bufferedReaderFactory, file, recordSeparatorPolicy, lineMapper);
	}


	@Bean @StepScope
	public DefaultRecordSeparatorPolicy termRecordSeparatorPolicy(
			@Value("#{jobExecutionContext['dwca.term.fieldsTerminatedBy']}") String quoteCharacter) {
		return buildRecordSeparatorPolicy(quoteCharacter);
	}

	@Bean @StepScope
	public DefaultLineMapper termLineMapper(
			@Qualifier("termLineTokenizer") LineTokenizer lineTokenizer,
			@Qualifier("termFieldSetMapper") FieldSetMapper fieldSetMapper) {
		return buildLineMapper(lineTokenizer, fieldSetMapper);
	}

	@Bean @StepScope
	public DelimitedLineTokenizer termLineTokenizer(
			@Value("#{jobExecutionContext['dwca.term.fieldNames']}") String[] names,
			@Value("#{jobExecutionContext['dwca.term.fieldsTerminatedBy']}") String delimiter,
			@Value("#{jobExecutionContext['dwca.term.fieldsEnclosedBy']}") Character quoteCharacter) {
		return buildLineTokenizer(names, delimiter, quoteCharacter);
	}

	@Bean @StepScope
	public org.powo.job.dwc.concept.FieldSetMapper termFieldSetMapper(
			@Value("#{jobExecutionContext['dwca.term.fieldNames']}") String[] fieldNames,
			@Value("#{jobExecutionContext['dwca.term.defaultValues']}") Map<String, String> defaultValues,
			@Qualifier("conversionService") ConversionService conversionService) {
		var mapper = new org.powo.job.dwc.concept.FieldSetMapper(conversionService);
		mapper.setFieldNames(fieldNames);
		mapper.setDefaultValues(defaultValues);
		return mapper;
	}

	// References

	@Bean @StepScope
	public FlatFileItemReader referenceReader(
			@Value("#{jobExecutionContext['dwca.reference.encoding']}") String encoding,
			@Value("#{jobExecutionContext['dwca.reference.ignoreHeaderLines']}") int linesToSkip,
			@Qualifier("bufferedReaderFactory") BufferedReaderFactory bufferedReaderFactory,
			@Value("#{jobExecutionContext['dwca.reference.file']}") String file,
			@Qualifier("referenceRecordSeparatorPolicy") RecordSeparatorPolicy recordSeparatorPolicy,
			@Qualifier("referenceLineMapper") LineMapper lineMapper) {
		return buildReader(encoding, linesToSkip, bufferedReaderFactory, file, recordSeparatorPolicy, lineMapper);
	}


	@Bean @StepScope
	public DefaultRecordSeparatorPolicy referenceRecordSeparatorPolicy(
			@Value("#{jobExecutionContext['dwca.reference.fieldsEnclosedBy']}") String quoteCharacter) {
		return buildRecordSeparatorPolicy(quoteCharacter);
	}

	@Bean @StepScope
	public DefaultLineMapper referenceLineMapper(
			@Qualifier("referenceLineTokenizer") LineTokenizer lineTokenizer,
			@Qualifier("referenceFieldSetMapper") FieldSetMapper fieldSetMapper) {
		return buildLineMapper(lineTokenizer, fieldSetMapper);
	}

	@Bean @StepScope
	public DelimitedLineTokenizer referenceLineTokenizer(
			@Value("#{jobExecutionContext['dwca.reference.fieldNames']}") String[] names,
			@Value("#{jobExecutionContext['dwca.reference.fieldsTerminatedBy']}") String delimiter,
			@Value("#{jobExecutionContext['dwca.reference.fieldsEnclosedBy']}") Character quoteCharacter) {
		return buildLineTokenizer(names, delimiter, quoteCharacter);
	}

	@Bean @StepScope
	public org.powo.job.dwc.reference.FieldSetMapper referenceFieldSetMapper(
			@Value("#{jobExecutionContext['dwca.reference.fieldNames']}") String[] fieldNames,
			@Value("#{jobExecutionContext['dwca.reference.defaultValues']}") Map<String, String> defaultValues,
			@Qualifier("conversionService") ConversionService conversionService) {
		var mapper = new org.powo.job.dwc.reference.FieldSetMapper(conversionService);
		mapper.setFieldNames(fieldNames);
		mapper.setDefaultValues(defaultValues);
		return mapper;
	}

	// Identifiers

	@Bean @StepScope
	public FlatFileItemReader identifierReader(
			@Value("#{jobExecutionContext['dwca.identifier.encoding']}") String encoding,
			@Value("#{jobExecutionContext['dwca.identifier.ignoreHeaderLines']}") int linesToSkip,
			@Qualifier("bufferedReaderFactory") BufferedReaderFactory bufferedReaderFactory,
			@Value("#{jobExecutionContext['dwca.identifier.file']}") String file,
			@Qualifier("identifierRecordSeparatorPolicy") RecordSeparatorPolicy recordSeparatorPolicy,
			@Qualifier("identifierLineMapper") LineMapper lineMapper) {
		return buildReader(encoding, linesToSkip, bufferedReaderFactory, file, recordSeparatorPolicy, lineMapper);
	}


	@Bean @StepScope
	public DefaultRecordSeparatorPolicy identifierRecordSeparatorPolicy(
			@Value("#{jobExecutionContext['dwca.identifier.fieldsEnclosedBy']}") String quoteCharacter) {
		return buildRecordSeparatorPolicy(quoteCharacter);
	}

	@Bean @StepScope
	public DefaultLineMapper identifierLineMapper(
			@Qualifier("identifierLineTokenizer") LineTokenizer lineTokenizer,
			@Qualifier("identifierFieldSetMapper") FieldSetMapper fieldSetMapper) {
		return buildLineMapper(lineTokenizer, fieldSetMapper);
	}

	@Bean @StepScope
	public DelimitedLineTokenizer identifierLineTokenizer(
			@Value("#{jobExecutionContext['dwca.identifier.fieldNames']}") String[] names,
			@Value("#{jobExecutionContext['dwca.identifier.fieldsTerminatedBy']}") String delimiter,
			@Value("#{jobExecutionContext['dwca.identifier.fieldsEnclosedBy']}") Character quoteCharacter) {
		return buildLineTokenizer(names, delimiter, quoteCharacter);
	}

	@Bean @StepScope
	public org.powo.job.dwc.identifier.FieldSetMapper identifierFieldSetMapper(
			@Value("#{jobExecutionContext['dwca.identifier.fieldNames']}") String[] fieldNames,
			@Value("#{jobExecutionContext['dwca.identifier.defaultValues']}") Map<String, String> defaultValues,
			@Qualifier("conversionService") ConversionService conversionService) {
		var mapper = new org.powo.job.dwc.identifier.FieldSetMapper(conversionService);
		mapper.setFieldNames(fieldNames);
		mapper.setDefaultValues(defaultValues);
		return mapper;
	}

	// Distribution

	@Bean @StepScope
	public FlatFileItemReader distributionReader(
			@Value("#{jobExecutionContext['dwca.distribution.encoding']}") String encoding,
			@Value("#{jobExecutionContext['dwca.distribution.ignoreHeaderLines']}") int linesToSkip,
			@Qualifier("bufferedReaderFactory") BufferedReaderFactory bufferedReaderFactory,
			@Value("#{jobExecutionContext['dwca.distribution.file']}") String file,
			@Qualifier("distributionRecordSeparatorPolicy") RecordSeparatorPolicy recordSeparatorPolicy,
			@Qualifier("distributionLineMapper") LineMapper lineMapper) {
		return buildReader(encoding, linesToSkip, bufferedReaderFactory, file, recordSeparatorPolicy, lineMapper);
	}


	@Bean @StepScope
	public DefaultRecordSeparatorPolicy distributionRecordSeparatorPolicy(
			@Value("#{jobExecutionContext['dwca.distribution.fieldsEnclosedBy']}") String quoteCharacter) {
		return buildRecordSeparatorPolicy(quoteCharacter);
	}

	@Bean @StepScope
	public DefaultLineMapper distributionLineMapper(
			@Qualifier("distributionLineTokenizer") LineTokenizer lineTokenizer,
			@Qualifier("distributionFieldSetMapper") FieldSetMapper fieldSetMapper) {
		return buildLineMapper(lineTokenizer, fieldSetMapper);
	}

	@Bean @StepScope
	public DelimitedLineTokenizer distributionLineTokenizer(
			@Value("#{jobExecutionContext['dwca.distribution.fieldNames']}") String[] names,
			@Value("#{jobExecutionContext['dwca.distribution.fieldsTerminatedBy']}") String delimiter,
			@Value("#{jobExecutionContext['dwca.distribution.fieldsEnclosedBy']}") Character quoteCharacter) {
		return buildLineTokenizer(names, delimiter, quoteCharacter);
	}

	@Bean @StepScope
	public org.powo.job.dwc.distribution.FieldSetMapper distributionFieldSetMapper(
			@Value("#{jobExecutionContext['dwca.distribution.fieldNames']}") String[] fieldNames,
			@Value("#{jobExecutionContext['dwca.distribution.defaultValues']}") Map<String, String> defaultValues,
			@Qualifier("conversionService") ConversionService conversionService) {
		var mapper = new org.powo.job.dwc.distribution.FieldSetMapper(conversionService);
		mapper.setFieldNames(fieldNames);
		mapper.setDefaultValues(defaultValues);
		return mapper;
	}

	// MeasurementOrFact

	@Bean @StepScope
	public FlatFileItemReader measurementOrFactReader(
			@Value("#{jobExecutionContext['dwca.measurementOrFact.encoding']}") String encoding,
			@Value("#{jobExecutionContext['dwca.measurementOrFact.ignoreHeaderLines']}") int linesToSkip,
			@Qualifier("bufferedReaderFactory") BufferedReaderFactory bufferedReaderFactory,
			@Value("#{jobExecutionContext['dwca.measurementOrFact.file']}") String file,
			@Qualifier("measurementOrFactRecordSeparatorPolicy") RecordSeparatorPolicy recordSeparatorPolicy,
			@Qualifier("measurementOrFactLineMapper") LineMapper lineMapper) {
		return buildReader(encoding, linesToSkip, bufferedReaderFactory, file, recordSeparatorPolicy, lineMapper);
	}


	@Bean @StepScope
	public DefaultRecordSeparatorPolicy measurementOrFactRecordSeparatorPolicy(
			@Value("#{jobExecutionContext['dwca.measurementOrFact.fieldsEnclosedBy']}") String quoteCharacter) {
		return buildRecordSeparatorPolicy(quoteCharacter);
	}

	@Bean @StepScope
	public DefaultLineMapper measurementOrFactLineMapper(
			@Qualifier("measurementOrFactLineTokenizer") LineTokenizer lineTokenizer,
			@Qualifier("measurementOrFactFieldSetMapper") FieldSetMapper fieldSetMapper) {
		return buildLineMapper(lineTokenizer, fieldSetMapper);
	}

	@Bean @StepScope
	public DelimitedLineTokenizer measurementOrFactLineTokenizer(
			@Value("#{jobExecutionContext['dwca.measurementOrFact.fieldNames']}") String[] names,
			@Value("#{jobExecutionContext['dwca.measurementOrFact.fieldsTerminatedBy']}") String delimiter,
			@Value("#{jobExecutionContext['dwca.measurementOrFact.fieldsEnclosedBy']}") Character quoteCharacter) {
		return buildLineTokenizer(names, delimiter, quoteCharacter);
	}

	@Bean @StepScope
	public org.powo.job.dwc.measurementorfact.FieldSetMapper measurementOrFactFieldSetMapper(
			@Value("#{jobExecutionContext['dwca.measurementOrFact.fieldNames']}") String[] fieldNames,
			@Value("#{jobExecutionContext['dwca.measurementOrFact.defaultValues']}") Map<String, String> defaultValues,
			@Qualifier("conversionService") ConversionService conversionService) {
		var mapper = new org.powo.job.dwc.measurementorfact.FieldSetMapper(conversionService);
		mapper.setFieldNames(fieldNames);
		mapper.setDefaultValues(defaultValues);
		return mapper;
	}

	// VernacularName

	@Bean @StepScope
	public FlatFileItemReader vernacularNameReader(
			@Value("#{jobExecutionContext['dwca.vernacularName.encoding']}") String encoding,
			@Value("#{jobExecutionContext['dwca.vernacularName.ignoreHeaderLines']}") int linesToSkip,
			@Qualifier("bufferedReaderFactory") BufferedReaderFactory bufferedReaderFactory,
			@Value("#{jobExecutionContext['dwca.vernacularName.file']}") String file,
			@Qualifier("vernacularNameSeparatorPolicy") RecordSeparatorPolicy recordSeparatorPolicy,
			@Qualifier("vernacularNameLineMapper") LineMapper lineMapper) {
		return buildReader(encoding, linesToSkip, bufferedReaderFactory, file, recordSeparatorPolicy, lineMapper);
	}


	@Bean @StepScope
	public DefaultRecordSeparatorPolicy vernacularNameSeparatorPolicy(
			@Value("#{jobExecutionContext['dwca.vernacularName.fieldsEnclosedBy']}") String quoteCharacter) {
		return buildRecordSeparatorPolicy(quoteCharacter);
	}

	@Bean @StepScope
	public DefaultLineMapper vernacularNameLineMapper(
			@Qualifier("vernacularNameLineTokenizer") LineTokenizer lineTokenizer,
			@Qualifier("vernacularNameFieldSetMapper") FieldSetMapper fieldSetMapper) {
		return buildLineMapper(lineTokenizer, fieldSetMapper);
	}

	@Bean @StepScope
	public DelimitedLineTokenizer vernacularNameLineTokenizer(
			@Value("#{jobExecutionContext['dwca.vernacularName.fieldNames']}") String[] names,
			@Value("#{jobExecutionContext['dwca.vernacularName.fieldsTerminatedBy']}") String delimiter,
			@Value("#{jobExecutionContext['dwca.vernacularName.fieldsEnclosedBy']}") Character quoteCharacter) {
		return buildLineTokenizer(names, delimiter, quoteCharacter);
	}

	@Bean @StepScope
	public org.powo.job.dwc.vernacularname.FieldSetMapper vernacularNameFieldSetMapper(
			@Value("#{jobExecutionContext['dwca.vernacularName.fieldNames']}") String[] fieldNames,
			@Value("#{jobExecutionContext['dwca.vernacularName.defaultValues']}") Map<String, String> defaultValues,
			@Qualifier("conversionService") ConversionService conversionService) {
		var mapper = new org.powo.job.dwc.vernacularname.FieldSetMapper(conversionService);
		mapper.setFieldNames(fieldNames);
		mapper.setDefaultValues(defaultValues);
		return mapper;
	}

	// TypeAndSpecimen

	@Bean @StepScope
	public FlatFileItemReader typeAndSpecimenReader(
			@Value("#{jobExecutionContext['dwca.typeAndSpecimen.encoding']}") String encoding,
			@Value("#{jobExecutionContext['dwca.typeAndSpecimen.ignoreHeaderLines']}") int linesToSkip,
			@Qualifier("bufferedReaderFactory") BufferedReaderFactory bufferedReaderFactory,
			@Value("#{jobExecutionContext['dwca.typeAndSpecimen.file']}") String file,
			@Qualifier("typeAndSpecimentSeparatorPolicy") RecordSeparatorPolicy recordSeparatorPolicy,
			@Qualifier("typeAndSpecimenLineMapper") LineMapper lineMapper) {
		return buildReader(encoding, linesToSkip, bufferedReaderFactory, file, recordSeparatorPolicy, lineMapper);
	}


	@Bean @StepScope
	public DefaultRecordSeparatorPolicy typeAndSpecimentSeparatorPolicy(
			@Value("#{jobExecutionContext['dwca.typeAndSpecimen.fieldsEnclosedBy']}") String quoteCharacter) {
		return buildRecordSeparatorPolicy(quoteCharacter);
	}

	@Bean @StepScope
	public DefaultLineMapper typeAndSpecimenLineMapper(
			@Qualifier("typeAndSpecimenLineTokenizer") LineTokenizer lineTokenizer,
			@Qualifier("typeAndSpecimenFieldSetMapper") FieldSetMapper fieldSetMapper) {
		return buildLineMapper(lineTokenizer, fieldSetMapper);
	}

	@Bean @StepScope
	public DelimitedLineTokenizer typeAndSpecimenLineTokenizer(
			@Value("#{jobExecutionContext['dwca.typeAndSpecimen.fieldNames']}") String[] names,
			@Value("#{jobExecutionContext['dwca.typeAndSpecimen.fieldsTerminatedBy']}") String delimiter,
			@Value("#{jobExecutionContext['dwca.typeAndSpecimen.fieldsEnclosedBy']}") Character quoteCharacter) {
		return buildLineTokenizer(names, delimiter, quoteCharacter);
	}

	@Bean @StepScope
	public org.powo.job.dwc.typeandspecimen.FieldSetMapper typeAndSpecimenFieldSetMapper(
			@Value("#{jobExecutionContext['dwca.typeAndSpecimen.fieldNames']}") String[] fieldNames,
			@Value("#{jobExecutionContext['dwca.typeAndSpecimen.defaultValues']}") Map<String, String> defaultValues,
			@Qualifier("conversionService") ConversionService conversionService) {
		var mapper = new org.powo.job.dwc.typeandspecimen.FieldSetMapper(conversionService);
		mapper.setFieldNames(fieldNames);
		mapper.setDefaultValues(defaultValues);
		return mapper;
	}

	// Identification

	@Bean @StepScope
	public FlatFileItemReader identificationReader(
			@Value("#{jobExecutionContext['dwca.identification.encoding']}") String encoding,
			@Value("#{jobExecutionContext['dwca.identification.ignoreHeaderLines']}") int linesToSkip,
			@Qualifier("bufferedReaderFactory") BufferedReaderFactory bufferedReaderFactory,
			@Value("#{jobExecutionContext['dwca.identification.file']}") String file,
			@Qualifier("identificationSeparatorPolicy") RecordSeparatorPolicy recordSeparatorPolicy,
			@Qualifier("identificationLineMapper") LineMapper lineMapper) {
		return buildReader(encoding, linesToSkip, bufferedReaderFactory, file, recordSeparatorPolicy, lineMapper);
	}


	@Bean @StepScope
	public DefaultRecordSeparatorPolicy identificationSeparatorPolicy(
			@Value("#{jobExecutionContext['dwca.identification.fieldsEnclosedBy']}") String quoteCharacter) {
		return buildRecordSeparatorPolicy(quoteCharacter);
	}

	@Bean @StepScope
	public DefaultLineMapper identificationLineMapper(
			@Qualifier("identificationLineTokenizer") LineTokenizer lineTokenizer,
			@Qualifier("identificationFieldSetMapper") FieldSetMapper fieldSetMapper) {
		return buildLineMapper(lineTokenizer, fieldSetMapper);
	}

	@Bean @StepScope
	public DelimitedLineTokenizer identificationLineTokenizer(
			@Value("#{jobExecutionContext['dwca.identification.fieldNames']}") String[] names,
			@Value("#{jobExecutionContext['dwca.identification.fieldsTerminatedBy']}") String delimiter,
			@Value("#{jobExecutionContext['dwca.identification.fieldsEnclosedBy']}") Character quoteCharacter) {
		return buildLineTokenizer(names, delimiter, quoteCharacter);
	}

	@Bean @StepScope
	public org.powo.job.dwc.identification.FieldSetMapper identificationFieldSetMapper(
			@Value("#{jobExecutionContext['dwca.identification.fieldNames']}") String[] fieldNames,
			@Value("#{jobExecutionContext['dwca.identification.defaultValues']}") Map<String, String> defaultValues,
			@Qualifier("conversionService") ConversionService conversionService) {
		var mapper = new org.powo.job.dwc.identification.FieldSetMapper(conversionService);
		mapper.setFieldNames(fieldNames);
		mapper.setDefaultValues(defaultValues);
		return mapper;
	}

	// Writing


	@Bean
	public HibernateSessionItemWriter itemWriter(@Qualifier("sessionFactory") SessionFactory sessionFactory) {
		var writer = new HibernateSessionItemWriter();
		writer.setSessionFactory(sessionFactory);
		writer.setClearSession(true);
		return writer;
	}

	// Steps

	@Bean
	public Step setTemporaryFilenames(
			JobRepository jobRepository,
			PlatformTransactionManager transactionManager,
			SetTemporaryFilenamesTasklet setTemporaryFilenamesTasklet,
			ChunkPerformanceLoggingListener chunkPerformanceLoggingListener) {
		return new StepBuilder("setTemporaryFilenames", jobRepository)
				.tasklet(setTemporaryFilenamesTasklet, transactionManager)
				.listener((StepExecutionListener) chunkPerformanceLoggingListener)
				.build();
	}

	@Bean
	public Step getDWCArchive(
			JobRepository jobRepository,
			PlatformTransactionManager transactionManager,
			@Qualifier("getDWCArchiveTasklet") MethodInvokingTaskletAdapter getDWCArchiveTasklet,
			ChunkPerformanceLoggingListener chunkPerformanceLoggingListener) {
		return new StepBuilder("getDWCArchive", jobRepository)
				.tasklet(getDWCArchiveTasklet, transactionManager)
				.listener((StepExecutionListener) chunkPerformanceLoggingListener)
				.build();
	}

	@Bean
	public Step cleanupResourcesNotModified(
			JobRepository jobRepository,
			PlatformTransactionManager transactionManager,
			MultiResourceDeletingTasklet dwcArchiveResourceDeletingTasklet,
			ChunkPerformanceLoggingListener chunkPerformanceLoggingListener) {
		return new StepBuilder("cleanupResourcesNotModified", jobRepository)
				.tasklet(dwcArchiveResourceDeletingTasklet, transactionManager)
				.listener((StepExecutionListener) chunkPerformanceLoggingListener)
				.build();
	}

	@Bean
	public Step unpackDWCArchive(
			JobRepository jobRepository,
			PlatformTransactionManager transactionManager,
			@Qualifier("unpackDWCArchiveTasklet") MethodInvokingTaskletAdapter unpackDWCArchiveTasklet,
			ChunkPerformanceLoggingListener chunkPerformanceLoggingListener) {
		return new StepBuilder("unpackDWCArchive", jobRepository)
				.tasklet(unpackDWCArchiveTasklet, transactionManager)
				.listener((StepExecutionListener) chunkPerformanceLoggingListener)
				.build();
	}

	@Bean
	public Step readArchiveMetadata(
			JobRepository jobRepository,
			PlatformTransactionManager transactionManager,
			@Qualifier("readDWCArchiveMetadataTasklet") MethodInvokingTaskletAdapter readDWCArchiveMetadataTasklet,
			ArchiveMetadataReader dwcArchiveMetadataReader,
			ChunkPerformanceLoggingListener chunkPerformanceLoggingListener) {
		return new StepBuilder("readArchiveMetadata", jobRepository)
				.tasklet(readDWCArchiveMetadataTasklet, transactionManager)
				.listener(dwcArchiveMetadataReader)
				.listener((StepExecutionListener) chunkPerformanceLoggingListener)
				.build();
	}

	@Bean
	public Step importCoreFile(
			JobRepository jobRepository,
			PlatformTransactionManager transactionManager,
			@Qualifier("taxonReader") FlatFileItemReader taxonReader,
			@Qualifier("taxonImportingProcessor") ItemProcessor taxonImportingProcessor,
			HibernateSessionItemWriter itemWriter,
			DwCProcessingExceptionProcessListener processingExceptionProcessListener,
			@Qualifier("taxonFieldSetMapper") FieldSetMapper taxonFieldSetMapper,
			ChunkPerformanceLoggingListener chunkPerformanceLoggingListener) {
		return buildChunkStep("importCoreFile", jobRepository, transactionManager, taxonReader, taxonImportingProcessor,
				itemWriter, 10000, processingExceptionProcessListener, taxonFieldSetMapper, taxonImportingProcessor,
				chunkPerformanceLoggingListener);
	}

	@Bean
	public Step importLinksOnly(
			JobRepository jobRepository,
			PlatformTransactionManager transactionManager,
			@Qualifier("taxonReader") FlatFileItemReader taxonReader,
			@Qualifier("taxonLinkingProcessor") ItemProcessor taxonLinkingProcessor,
			HibernateSessionItemWriter itemWriter,
			DwCProcessingExceptionProcessListener processingExceptionProcessListener,
			@Qualifier("taxonFieldSetMapper") FieldSetMapper taxonFieldSetMapper,
			ChunkPerformanceLoggingListener chunkPerformanceLoggingListener) {
		return buildChunkStep("importLinksOnly", jobRepository, transactionManager, taxonReader, taxonLinkingProcessor,
				itemWriter, 10000, processingExceptionProcessListener, taxonFieldSetMapper,
				chunkPerformanceLoggingListener);
	}

	@Bean
	public Step processDescriptionFile(
			JobRepository jobRepository,
			PlatformTransactionManager transactionManager,
			@Qualifier("descriptionReader") FlatFileItemReader descriptionReader,
			@Qualifier("descriptionProcessor") ItemProcessor descriptionProcessor,
			HibernateSessionItemWriter itemWriter,
			@Qualifier("descriptionFieldSetMapper") FieldSetMapper descriptionFieldSetMapper,
			DwCProcessingExceptionProcessListener processingExceptionProcessListener,
			ChunkPerformanceLoggingListener chunkPerformanceLoggingListener) {
		return buildChunkStep("processDescriptionFile", jobRepository, transactionManager, descriptionReader,
				descriptionProcessor, itemWriter, 50000, descriptionFieldSetMapper, descriptionProcessor,
				processingExceptionProcessListener, chunkPerformanceLoggingListener);
	}

	@Bean
	public Step processTermFile(
			JobRepository jobRepository,
			PlatformTransactionManager transactionManager,
			@Qualifier("termReader") FlatFileItemReader termReader,
			@Qualifier("termProcessor") ItemProcessor termProcessor,
			HibernateSessionItemWriter itemWriter,
			DwCProcessingExceptionProcessListener processingExceptionProcessListener,
			@Qualifier("termFieldSetMapper") FieldSetMapper termFieldSetMapper,
			ChunkPerformanceLoggingListener chunkPerformanceLoggingListener) {
		return buildChunkStep("processTermFile", jobRepository, transactionManager, termReader, termProcessor, itemWriter, 10000,
				processingExceptionProcessListener, termFieldSetMapper, termProcessor,
				chunkPerformanceLoggingListener);
	}

	@Bean
	public Step processImageFile(
			JobRepository jobRepository,
			PlatformTransactionManager transactionManager,
			@Qualifier("imageReader") FlatFileItemReader imageReader,
			@Qualifier("imageProcessor") ItemProcessor imageProcessor,
			HibernateSessionItemWriter itemWriter,
			DwCProcessingExceptionProcessListener processingExceptionProcessListener,
			@Qualifier("imageFieldSetMapper") FieldSetMapper imageFieldSetMapper,
			ChunkPerformanceLoggingListener chunkPerformanceLoggingListener) {
		return buildChunkStep("processImageFile", jobRepository, transactionManager, imageReader, imageProcessor, itemWriter, 10000,
				processingExceptionProcessListener, imageFieldSetMapper, imageProcessor,
				chunkPerformanceLoggingListener);
	}

	@Bean
	public Step processReferenceFile(
			JobRepository jobRepository,
			PlatformTransactionManager transactionManager,
			@Qualifier("referenceReader") FlatFileItemReader referenceReader,
			@Qualifier("referenceProcessor") ItemProcessor referenceProcessor,
			HibernateSessionItemWriter itemWriter,
			@Qualifier("referenceFieldSetMapper") FieldSetMapper referenceFieldSetMapper,
			DwCProcessingExceptionProcessListener processingExceptionProcessListener,
			ChunkPerformanceLoggingListener chunkPerformanceLoggingListener) {
		return buildChunkStep("processReferenceFile", jobRepository, transactionManager, referenceReader,
				referenceProcessor, itemWriter, 10000, referenceFieldSetMapper, processingExceptionProcessListener,
				referenceProcessor, chunkPerformanceLoggingListener);
	}

	@Bean
	public Step processIdentifierFile(
			JobRepository jobRepository,
			PlatformTransactionManager transactionManager,
			@Qualifier("identifierReader") FlatFileItemReader identifierReader,
			@Qualifier("identifierProcessor") ItemProcessor identifierProcessor,
			HibernateSessionItemWriter itemWriter,
			@Qualifier("identifierFieldSetMapper") FieldSetMapper identifierFieldSetMapper,
			DwCProcessingExceptionProcessListener processingExceptionProcessListener,
			ChunkPerformanceLoggingListener chunkPerformanceLoggingListener) {
		return buildChunkStep("processIdentifierFile", jobRepository, transactionManager, identifierReader,
				identifierProcessor, itemWriter, 10000, identifierFieldSetMapper, processingExceptionProcessListener,
				identifierProcessor, chunkPerformanceLoggingListener);
	}

	@Bean
	public Step processIdentificationFile(
			JobRepository jobRepository,
			PlatformTransactionManager transactionManager,
			@Qualifier("identificationReader") FlatFileItemReader identificationReader,
			@Qualifier("identificationProcessor") ItemProcessor identificationProcessor,
			HibernateSessionItemWriter itemWriter,
			@Qualifier("identificationFieldSetMapper") FieldSetMapper identificationFieldSetMapper,
			DwCProcessingExceptionProcessListener processingExceptionProcessListener,
			ChunkPerformanceLoggingListener chunkPerformanceLoggingListener) {
		return buildChunkStep("processIdentificationFile", jobRepository, transactionManager, identificationReader,
				identificationProcessor, itemWriter, 10000, identificationFieldSetMapper,
				processingExceptionProcessListener, identificationProcessor,
				chunkPerformanceLoggingListener);
	}

	@Bean
	public Step processDistributionFile(
			JobRepository jobRepository,
			PlatformTransactionManager transactionManager,
			@Qualifier("distributionReader") FlatFileItemReader distributionReader,
			@Qualifier("distributionProcessor") ItemProcessor distributionProcessor,
			HibernateSessionItemWriter itemWriter,
			@Qualifier("distributionFieldSetMapper") FieldSetMapper distributionFieldSetMapper,
			DwCProcessingExceptionProcessListener processingExceptionProcessListener,
			ChunkPerformanceLoggingListener chunkPerformanceLoggingListener) {
		return buildChunkStep("processDistributionFile", jobRepository, transactionManager, distributionReader,
				distributionProcessor, itemWriter, 10000, distributionFieldSetMapper,
				processingExceptionProcessListener, distributionProcessor,
				chunkPerformanceLoggingListener);
	}

	@Bean
	public Step processMeasurementOrFactFile(
			JobRepository jobRepository,
			PlatformTransactionManager transactionManager,
			@Qualifier("measurementOrFactReader") FlatFileItemReader measurementOrFactReader,
			@Qualifier("measurementOrFactProcessor") ItemProcessor measurementOrFactProcessor,
			HibernateSessionItemWriter itemWriter,
			@Qualifier("measurementOrFactFieldSetMapper") FieldSetMapper measurementOrFactFieldSetMapper,
			DwCProcessingExceptionProcessListener processingExceptionProcessListener,
			ChunkPerformanceLoggingListener chunkPerformanceLoggingListener) {
		return buildChunkStep("processMeasurementOrFactFile", jobRepository, transactionManager, measurementOrFactReader,
				measurementOrFactProcessor, itemWriter, 10000, measurementOrFactFieldSetMapper,
				processingExceptionProcessListener, measurementOrFactProcessor,
				chunkPerformanceLoggingListener);
	}

	@Bean
	public Step processVernacularNameFile(
			JobRepository jobRepository,
			PlatformTransactionManager transactionManager,
			@Qualifier("vernacularNameReader") FlatFileItemReader vernacularNameReader,
			@Qualifier("vernacularNameProcessor") ItemProcessor vernacularNameProcessor,
			HibernateSessionItemWriter itemWriter,
			@Qualifier("vernacularNameFieldSetMapper") FieldSetMapper vernacularNameFieldSetMapper,
			DwCProcessingExceptionProcessListener processingExceptionProcessListener,
			ChunkPerformanceLoggingListener chunkPerformanceLoggingListener) {
		return buildChunkStep("processVernacularNameFile", jobRepository, transactionManager, vernacularNameReader,
				vernacularNameProcessor, itemWriter, 10000, vernacularNameFieldSetMapper,
				processingExceptionProcessListener, vernacularNameProcessor,
				chunkPerformanceLoggingListener);
	}

	@Bean
	public Step processTypeAndSpecimenFile(
			JobRepository jobRepository,
			PlatformTransactionManager transactionManager,
			@Qualifier("typeAndSpecimenReader") FlatFileItemReader typeAndSpecimenReader,
			@Qualifier("typeAndSpecimenProcessor") ItemProcessor typeAndSpecimenProcessor,
			HibernateSessionItemWriter itemWriter,
			@Qualifier("typeAndSpecimenFieldSetMapper") FieldSetMapper typeAndSpecimenFieldSetMapper,
			DwCProcessingExceptionProcessListener processingExceptionProcessListener,
			ChunkPerformanceLoggingListener chunkPerformanceLoggingListener) {
		return buildChunkStep("processTypeAndSpecimenFile", jobRepository, transactionManager, typeAndSpecimenReader,
				typeAndSpecimenProcessor, itemWriter, 10000, typeAndSpecimenFieldSetMapper,
				processingExceptionProcessListener, typeAndSpecimenProcessor,
				chunkPerformanceLoggingListener);
	}

	@Bean
	public Step cleanupResources(
			JobRepository jobRepository,
			PlatformTransactionManager transactionManager,
			MultiResourceDeletingTasklet dwcArchiveResourceDeletingTasklet,
			ChunkPerformanceLoggingListener chunkPerformanceLoggingListener) {
		return new StepBuilder("cleanupResources", jobRepository)
				.tasklet(dwcArchiveResourceDeletingTasklet, transactionManager)
				.listener((StepExecutionListener) chunkPerformanceLoggingListener)
				.build();
	}

	@Bean
	public Job darwinCoreArchiveHarvestingJob(
			JobRepository jobRepository,
			Map<String, Step> steps,
			HarvestRunListener harvestRunListener) {
		var job = new DarwinCoreArchiveHarvestingJob(steps);
		job.setJobRepository(jobRepository);
		job.registerJobExecutionListener(harvestRunListener);
		return job;
	}
}
