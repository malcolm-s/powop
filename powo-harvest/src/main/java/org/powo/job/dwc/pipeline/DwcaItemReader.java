package org.powo.job.dwc.pipeline;

import java.util.HashMap;
import java.util.Map;

import org.springframework.batch.core.job.JobExecution;
import org.springframework.batch.core.step.StepExecution;
import org.springframework.batch.infrastructure.item.ExecutionContext;
import org.springframework.batch.infrastructure.item.ItemReader;
import org.springframework.batch.infrastructure.item.ItemStream;
import org.springframework.batch.infrastructure.item.ItemStreamException;
import org.springframework.batch.infrastructure.item.file.BufferedReaderFactory;
import org.springframework.batch.infrastructure.item.file.FlatFileItemReader;
import org.springframework.batch.infrastructure.item.file.mapping.DefaultLineMapper;
import org.springframework.batch.infrastructure.item.file.separator.DefaultRecordSeparatorPolicy;
import org.springframework.batch.infrastructure.item.file.transform.DelimitedLineTokenizer;
import org.springframework.core.convert.ConversionService;
import org.springframework.core.io.FileSystemResource;

/**
 * Generic reader for one Darwin Core file. If the step is disabled by mode or
 * missing metadata, it returns no records.
 */
public class DwcaItemReader implements ItemReader<DarwinCoreRecord>, ItemStream {

	private final FlatFileItemReader<DarwinCoreRecord> delegate;

	public DwcaItemReader(FlatFileItemReader<DarwinCoreRecord> delegate) {
		this.delegate = delegate;
	}

	public static DwcaItemReader create(ImportDefinition<?> definition, JobExecution jobExecution,
			BufferedReaderFactory bufferedReaderFactory, ConversionService conversionService) {
		var context = jobExecution.getExecutionContext();
		var prefix = definition.prefix();
		if (!isEnabled(definition, jobExecution)) {
			return new DwcaItemReader(null);
		}
		var file = context.getString("dwca." + prefix + ".file");
		if (file == null) {
			return new DwcaItemReader(null);
		}
		var fieldNames = (String[]) context.get("dwca." + prefix + ".fieldNames");
		var defaultValues = defaultValues(context, "dwca." + prefix + ".defaultValues");
		var encoding = context.getString("dwca." + prefix + ".encoding");
		var linesToSkip = context.getInt("dwca." + prefix + ".ignoreHeaderLines");
		var delimiter = context.getString("dwca." + prefix + ".fieldsTerminatedBy");
		var quoteCharacter = quoteCharacter(context, "dwca." + prefix + ".fieldsEnclosedBy");
		var imagePrefix = jobExecution.getJobParameters().getString("prefix");
		var mapping = definition.mapping(conversionService, imagePrefix);
		var fieldSetMapper = new DwcaRecordMapper<>(mapping, conversionService, fieldNames, defaultValues);
		var lineMapper = new DefaultLineMapper<DarwinCoreRecord>();
		lineMapper.setLineTokenizer(tokenizer(fieldNames, delimiter, quoteCharacter));
		lineMapper.setFieldSetMapper(fieldSetMapper);
		var reader = new FlatFileItemReader<DarwinCoreRecord>(lineMapper);
		reader.setEncoding(encoding);
		reader.setLinesToSkip(linesToSkip);
		reader.setBufferedReaderFactory(bufferedReaderFactory);
		reader.setResource(new FileSystemResource(file));
		var policy = new DefaultRecordSeparatorPolicy();
		policy.setQuoteCharacter(String.valueOf(quoteCharacter));
		reader.setRecordSeparatorPolicy(policy);
		return new DwcaItemReader(reader);
	}

	private static boolean isEnabled(ImportDefinition<?> definition, JobExecution jobExecution) {
		var fileKey = "dwca." + definition.prefix() + ".file";
		if (!jobExecution.getExecutionContext().containsKey(fileKey)) {
			return false;
		}
		if (!definition.isExtension()) {
			return true;
		}
		return ProcessingMode.isImportEnabled(jobExecution, definition.jobParameter(), definition.importMode());
	}

	private static DelimitedLineTokenizer tokenizer(String[] fieldNames, String delimiter, char quoteCharacter) {
		var tokenizer = new DelimitedLineTokenizer();
		tokenizer.setNames(fieldNames);
		tokenizer.setDelimiter(delimiter);
		tokenizer.setQuoteCharacter(quoteCharacter);
		tokenizer.setStrict(false);
		return tokenizer;
	}

	private static char quoteCharacter(ExecutionContext context, String key) {
		var value = context.get(key);
		if (value instanceof Character character) {
			return character;
		}
		if (value instanceof String string && !string.isEmpty()) {
			return string.charAt(0);
		}
		return '\u0000';
	}

	@SuppressWarnings("unchecked")
	private static Map<String, String> defaultValues(ExecutionContext context, String key) {
		var values = (Map<String, String>) context.get(key);
		return values == null ? new HashMap<>() : values;
	}

	@Override
	public DarwinCoreRecord read() throws Exception {
		return delegate == null ? null : delegate.read();
	}

	@Override
	public void open(ExecutionContext executionContext) throws ItemStreamException {
		if (delegate != null) {
			delegate.open(executionContext);
		}
	}

	@Override
	public void update(ExecutionContext executionContext) throws ItemStreamException {
		if (delegate != null) {
			delegate.update(executionContext);
		}
	}

	@Override
	public void close() throws ItemStreamException {
		if (delegate != null) {
			delegate.close();
		}
	}

	/**
	 * Creates a reader for tests with an explicit step execution context.
	 */
	public static DwcaItemReader create(ImportDefinition<?> definition, StepExecution stepExecution,
			BufferedReaderFactory bufferedReaderFactory, ConversionService conversionService) {
		return create(definition, stepExecution.getJobExecution(), bufferedReaderFactory, conversionService);
	}

}
