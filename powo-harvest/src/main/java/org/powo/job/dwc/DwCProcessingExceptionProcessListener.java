/*
 * This is eMonocot, a global online biodiversity information resource.
 *
 * Copyright © 2011–2015 The Board of Trustees of the Royal Botanic Gardens, Kew and The University of Oxford
 *
 * eMonocot is free software: you can redistribute it and/or modify it under the terms of the
 * GNU Affero General Public License as published by the Free Software Foundation, either version 3
 * of the License, or (at your option) any later version.
 *
 * eMonocot is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even
 * the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Affero General Public License for more details.
 *
 * The complete text of the GNU Affero General Public License is in the source repository as the file
 * ‘COPYING’.  It is also available from <http://www.gnu.org/licenses/>.
 */
package org.powo.job.dwc;

import java.util.Map;

import org.powo.api.AnnotationService;
import org.powo.api.OrganisationService;
import org.powo.harvest.common.AbstractRecordAnnotator;
import org.powo.job.dwc.exception.CannotFindRecordException;
import org.powo.job.dwc.exception.DarwinCoreProcessingException;
import org.powo.model.Annotation;
import org.powo.model.Base;
import org.powo.model.constants.AnnotationCode;
import org.powo.model.constants.AnnotationType;
import org.powo.model.constants.RecordType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.batch.core.listener.ItemProcessListener;
import org.springframework.batch.core.listener.ItemReadListener;
import org.springframework.batch.core.listener.ItemWriteListener;
import org.springframework.batch.core.configuration.annotation.StepScope;
import org.springframework.batch.infrastructure.item.Chunk;
import org.springframework.batch.infrastructure.item.file.FlatFileParseException;
import org.springframework.stereotype.Component;
import org.springframework.validation.BindException;

/**
 *
 * @author ben
 *
 */
@Component("processingExceptionProcessListener")
@StepScope
public class DwCProcessingExceptionProcessListener extends
AbstractRecordAnnotator implements ItemProcessListener<Base, Base>,
ItemReadListener<Base>, ItemWriteListener<Base> {

	private static final Map<String, RecordType> STEP_RECORD_TYPES = Map.ofEntries(
			Map.entry("processCoreFile", RecordType.Taxon),
			Map.entry("processDescriptionFile", RecordType.Description),
			Map.entry("processIdentifierFile", RecordType.Identifier),
			Map.entry("processIdentificationFile", RecordType.Identification),
			Map.entry("processImageFile", RecordType.Image),
			Map.entry("handleBinaryImages", RecordType.Image),
			Map.entry("processReferenceFile", RecordType.Reference),
			Map.entry("processDistributionFile", RecordType.Distribution),
			Map.entry("processMeasurementOrFactFile", RecordType.MeasurementOrFact),
			Map.entry("processVernacularNameFile", RecordType.VernacularName),
			Map.entry("processTypeAndSpecimenFile", RecordType.TypeAndSpecimen));

	private Logger logger = LoggerFactory.getLogger(DwCProcessingExceptionProcessListener.class);

	public DwCProcessingExceptionProcessListener(final OrganisationService organisationService,
			final AnnotationService annotationService) {
		super(organisationService, annotationService);
	}

	public void beforeProcess(final Base item) {

	}

	public void afterProcess(final Base item, final Base result) {

	}

	public final void onProcessError(final Base item, final Exception e) {
		var annotation = new Annotation();
		annotation.setRecordType(recordTypeFor(item));
		annotation.setJobId(stepExecution.getJobExecutionId());
		if (e instanceof DarwinCoreProcessingException) {
			applyDarwinCoreProcessingException(annotation, (DarwinCoreProcessingException) e);
		} else {
			applyGenericProcessError(annotation, item, e);
		}
		annotation.setText(e.getMessage());
		super.annotate(annotation);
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
		annotation.setCode(AnnotationCode.BadData);//TODO Replace with generic 'Something went wrong'
		annotation.setValue(stepExecution.getStepName() + " for "
				+ (item == null ? " unparsed item" : item.getIdentifier()));
		annotation.setType(AnnotationType.Error);
	}

	private RecordType getRecordType() {
		return DwCProcessingExceptionProcessListener.stepNameToRecordType(stepExecution.getStepName());
	}

	/**
	 *
	 * @return the record type we are currently processing
	 */
	public static RecordType stepNameToRecordType(String stepName) {
		return STEP_RECORD_TYPES.get(stepName);
	}

	public void afterRead(final Base base) {

	}

	public void beforeRead() {

	}

	public final void onReadError(final Exception e) {
		if (e instanceof FlatFileParseException) {
			var parseException = (FlatFileParseException) e;

			if (parseException.getCause() != null) {
				logger.error("Read error at line {} - {}", parseException.getLineNumber(),
						parseException.getCause().getMessage());
			} else {
				logger.error(parseException.getMessage());
			}

			var annotation = buildAnnotation(parseException);
			super.annotate(annotation);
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
		Throwable cause = parseException.getCause();
		if (cause == null) {
			annotation.setCode(AnnotationCode.BadRecord);
		} else if (CannotFindRecordException.class.equals(cause.getClass())) {
			annotation.setCode(AnnotationCode.BadIdentifier);
			annotation.setValue(((CannotFindRecordException) cause).getValue());
		} else if (BindException.class.equals(cause.getClass())) {
			annotation.setCode(AnnotationCode.BadField);
			BindException be = (BindException) cause;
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
