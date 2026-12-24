package org.powo.job.dwc;

import java.util.Map;

import org.powo.job.dwc.exception.CannotFindRecordException;
import org.powo.job.dwc.exception.DarwinCoreProcessingException;
import org.powo.model.Annotation;
import org.powo.model.Base;
import org.powo.model.constants.AnnotationCode;
import org.powo.model.constants.AnnotationType;
import org.powo.model.constants.RecordType;
import org.powo.persistence.repository.AnnotationRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.batch.core.ExitStatus;
import org.springframework.batch.core.listener.ItemProcessListener;
import org.springframework.batch.core.listener.ItemReadListener;
import org.springframework.batch.core.listener.ItemWriteListener;
import org.springframework.batch.core.listener.StepExecutionListener;
import org.springframework.batch.core.configuration.annotation.StepScope;
import org.springframework.batch.core.step.StepExecution;
import org.springframework.batch.infrastructure.item.Chunk;
import org.springframework.batch.infrastructure.item.file.FlatFileParseException;
import org.springframework.stereotype.Component;
import org.springframework.validation.BindException;

/**
 * Records annotations for read and process errors in a harvest step.
 */
@Component("processingExceptionProcessListener")
@StepScope
public class DwCProcessingExceptionProcessListener implements ItemProcessListener<Base, Base>,
		ItemReadListener<Base>, ItemWriteListener<Base>, StepExecutionListener {

	private static final Map<String, RecordType> STEP_RECORD_TYPES = Map.ofEntries(
			Map.entry("importCoreFile", RecordType.Taxon),
			Map.entry("importLinksOnly", RecordType.Taxon),
			Map.entry("processDescriptionFile", RecordType.Description),
			Map.entry("processIdentifierFile", RecordType.Identifier),
			Map.entry("processIdentificationFile", RecordType.Identification),
			Map.entry("processImageFile", RecordType.Image),
			Map.entry("processTermFile", RecordType.Concept),
			Map.entry("processReferenceFile", RecordType.Reference),
			Map.entry("processDistributionFile", RecordType.Distribution),
			Map.entry("processMeasurementOrFactFile", RecordType.MeasurementOrFact),
			Map.entry("processVernacularNameFile", RecordType.VernacularName),
			Map.entry("processTypeAndSpecimenFile", RecordType.TypeAndSpecimen));

	private static final Logger logger = LoggerFactory.getLogger(DwCProcessingExceptionProcessListener.class);

	private final AnnotationRepository annotationRepository;

	private StepExecution stepExecution;

	public DwCProcessingExceptionProcessListener(final AnnotationRepository annotationRepository) {
		this.annotationRepository = annotationRepository;
	}

	@Override
	public void beforeStep(StepExecution stepExecution) {
		this.stepExecution = stepExecution;
	}

	@Override
	public ExitStatus afterStep(StepExecution stepExecution) {
		return null;
	}

	@Override
	public void beforeProcess(final Base item) {
	}

	@Override
	public void afterProcess(final Base item, final Base result) {
	}

	@Override
	public final void onProcessError(final Base item, final Exception e) {
		var annotation = new Annotation();
		annotation.setRecordType(recordTypeFor(item));
		annotation.setJobId(stepExecution.getJobExecutionId());
		if (e instanceof DarwinCoreProcessingException processingException) {
			applyDarwinCoreProcessingException(annotation, processingException);
		} else {
			applyGenericProcessError(annotation, item, e);
		}
		annotation.setText(e.getMessage());
		annotationRepository.save(annotation);
	}

	private RecordType recordTypeFor(final Base item) {
		try {
			return RecordType.valueOf(item.getClass().getSimpleName());
		} catch (Exception ex) {
			return getRecordType();
		}
	}

	private void applyDarwinCoreProcessingException(final Annotation annotation,
			final DarwinCoreProcessingException e) {
		logger.error("DarwinCoreProcessing error " + e.getMessage());
		logger.debug(e.getCode() + " | " + e.getMessage());
		annotation.setCode(e.getCode());
		annotation.setValue(e.getValue());
		annotation.setType(e.getType());
	}

	private void applyGenericProcessError(final Annotation annotation, final Base item, final Exception e) {
		logger.error("Process error " + e.getMessage(), e);
		annotation.setCode(AnnotationCode.BadData);
		annotation.setValue(stepExecution.getStepName() + " for "
				+ (item == null ? " unparsed item" : item.getIdentifier()));
		annotation.setType(AnnotationType.Error);
	}

	private RecordType getRecordType() {
		return DwCProcessingExceptionProcessListener.stepNameToRecordType(stepExecution.getStepName());
	}

	public static RecordType stepNameToRecordType(String stepName) {
		return STEP_RECORD_TYPES.get(stepName);
	}

	@Override
	public void afterRead(final Base base) {
	}

	@Override
	public void beforeRead() {
	}

	@Override
	public final void onReadError(final Exception e) {
		if (e instanceof FlatFileParseException) {
			var parseException = (FlatFileParseException) e;
			if (parseException.getCause() != null) {
				logger.error("Read error at line {} - {}", parseException.getLineNumber(),
						parseException.getCause().getMessage());
			} else {
				logger.error(parseException.getMessage());
			}
			annotationRepository.save(buildAnnotation(parseException));
		}
	}

	private Annotation buildAnnotation(FlatFileParseException parseException) {
		var annotation = new Annotation();
		var message = new StringBuffer();
		message.append(parseException.getMessage());
		if (parseException.getCause() != null) {
			message.append(" " + parseException.getCause().getMessage());
			logger.debug("FlatFileParseException | " + parseException.getMessage()
					+ " Cause " + parseException.getCause().getMessage());
			applyParseExceptionCause(annotation, parseException);
		}
		annotation.setJobId(stepExecution.getJobExecutionId());
		annotation.setRecordType(getRecordType());
		annotation.setType(AnnotationType.Error);
		annotation.setText(message.toString());
		return annotation;
	}

	private void applyParseExceptionCause(Annotation annotation, FlatFileParseException parseException) {
		var cause = parseException.getCause();
		if (cause == null) {
			annotation.setCode(AnnotationCode.BadRecord);
		} else if (CannotFindRecordException.class.equals(cause.getClass())) {
			annotation.setCode(AnnotationCode.BadIdentifier);
			annotation.setValue(((CannotFindRecordException) cause).getValue());
		} else if (BindException.class.equals(cause.getClass())) {
			annotation.setCode(AnnotationCode.BadField);
			var be = (BindException) cause;
			var fieldError = be.getFieldError();
			annotation.setValue(fieldError == null ? null : fieldError.getField());
		} else {
			annotation.setCode(AnnotationCode.BadRecord);
		}
	}

	@Override
	public void beforeWrite(Chunk<? extends Base> items) {
	}

	@Override
	public void afterWrite(Chunk<? extends Base> items) {
	}

	@Override
	public void onWriteError(Exception exception, Chunk<? extends Base> items) {
		logger.error(exception.getLocalizedMessage());
	}

}
