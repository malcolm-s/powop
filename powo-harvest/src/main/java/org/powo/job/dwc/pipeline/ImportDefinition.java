package org.powo.job.dwc.pipeline;

import java.util.function.BiFunction;
import java.util.function.Function;

import org.powo.model.constants.ContentType;
import org.springframework.core.convert.ConversionService;

/**
 * Describes one Darwin Core file and how to read and process its records.
 */
public final class ImportDefinition<T extends DarwinCoreRecord> {

	private final String prefix;

	private final String stepName;

	private final String jobParameter;

	private final String importMode;

	private final int order;

	private final int skipLimit;

	private final BiFunction<ConversionService, String, RecordMapping<T>> mappingFactory;

	private final Function<ImportSession, RecordProcessor<T>> processorFactory;

	private ImportDefinition(String prefix, String stepName, String jobParameter, String importMode,
			int order, int skipLimit, BiFunction<ConversionService, String, RecordMapping<T>> mappingFactory,
			Function<ImportSession, RecordProcessor<T>> processorFactory) {
		this.prefix = prefix;
		this.stepName = stepName;
		this.jobParameter = jobParameter;
		this.importMode = importMode;
		this.order = order;
		this.skipLimit = skipLimit;
		this.mappingFactory = mappingFactory;
		this.processorFactory = processorFactory;
	}

	public static <T extends DarwinCoreRecord> ImportDefinition<T> core(String prefix, String stepName, int skipLimit,
			BiFunction<ConversionService, String, RecordMapping<T>> mappingFactory,
			Function<ImportSession, RecordProcessor<T>> processorFactory) {
		return new ImportDefinition<>(prefix, stepName, null, null, 0, skipLimit, mappingFactory, processorFactory);
	}

	public static <T extends DarwinCoreRecord> ImportDefinition<T> extension(ContentType contentType, String prefix,
			String stepName, int order, int skipLimit,
			BiFunction<ConversionService, String, RecordMapping<T>> mappingFactory,
			Function<ImportSession, RecordProcessor<T>> processorFactory) {
		return new ImportDefinition<>(prefix, stepName, contentType.getJobParameter(), contentType.getImportMode(),
				order, skipLimit, mappingFactory, processorFactory);
	}

	public String prefix() {
		return prefix;
	}

	public String stepName() {
		return stepName;
	}

	public String jobParameter() {
		return jobParameter;
	}

	public String importMode() {
		return importMode;
	}

	public int order() {
		return order;
	}

	public int skipLimit() {
		return skipLimit;
	}

	public boolean isExtension() {
		return jobParameter != null;
	}

	@SuppressWarnings("unchecked")
	public RecordMapping<DarwinCoreRecord> mapping(ConversionService conversionService, String imagePrefix) {
		return (RecordMapping<DarwinCoreRecord>) mappingFactory.apply(conversionService, imagePrefix);
	}

	@SuppressWarnings("unchecked")
	public RecordProcessor<DarwinCoreRecord> processor(ImportSession session) {
		return (RecordProcessor<DarwinCoreRecord>) processorFactory.apply(session);
	}

}
