package org.powo.job.dwc;

import static org.easymock.EasyMock.capture;
import static org.easymock.EasyMock.expect;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.easymock.EasyMock;
import org.junit.jupiter.api.Test;
import org.powo.job.dwc.description.DescriptionRecord;
import org.powo.job.dwc.exception.DarwinCoreProcessingException;
import org.powo.model.Annotation;
import org.powo.model.constants.AnnotationCode;
import org.powo.model.constants.AnnotationType;
import org.powo.model.constants.RecordType;
import org.powo.persistence.repository.AnnotationRepository;
import org.springframework.batch.core.job.JobExecution;
import org.springframework.batch.core.job.JobInstance;
import org.springframework.batch.core.job.parameters.JobParameters;
import org.springframework.batch.core.step.StepExecution;
import org.springframework.batch.infrastructure.item.file.FlatFileParseException;
import org.springframework.validation.BindException;

public class DwCProcessingExceptionProcessListenerTest {

	private StepExecution stepExecution(String stepName) {
		return new StepExecution(stepName, new JobExecution(1L, new JobInstance(1L, "job"), new JobParameters()));
	}

	@Test
	public void testStepNameToRecordType() {
		assertEquals(RecordType.Taxon, DwCProcessingExceptionProcessListener.stepNameToRecordType("importCoreFile"));
		assertEquals(RecordType.Taxon, DwCProcessingExceptionProcessListener.stepNameToRecordType("importLinksOnly"));
		assertEquals(RecordType.Concept, DwCProcessingExceptionProcessListener.stepNameToRecordType("processTermFile"));
		assertEquals(RecordType.Description,
				DwCProcessingExceptionProcessListener.stepNameToRecordType("processDescriptionFile"));
		assertNull(DwCProcessingExceptionProcessListener.stepNameToRecordType("unknown"));
	}

	@Test
	public void testOnProcessErrorCreatesDarwinCoreAnnotation() {
		var repository = (AnnotationRepository) EasyMock.createMock(AnnotationRepository.class);
		var listener = new DwCProcessingExceptionProcessListener(repository);
		listener.beforeStep(stepExecution("processDescriptionFile"));
		var description = new DescriptionRecord();
		description.setIdentifier("desc:1");
		var exception = DarwinCoreProcessingException.requiredField("missing field",
				RecordType.Description, "desc:1");
		var captor = EasyMock.<Annotation>newCapture();
		expect(repository.save(capture(captor))).andReturn(null);
		EasyMock.replay(repository);
		listener.onProcessError(description, exception);
		EasyMock.verify(repository);
		var annotation = captor.getValue();
		assertEquals(RecordType.Description, annotation.getRecordType());
		assertEquals(Long.valueOf(1L), annotation.getJobId());
		assertEquals(AnnotationCode.BadField, annotation.getCode());
		assertEquals("desc:1", annotation.getValue());
		assertEquals(AnnotationType.Error, annotation.getType());
		assertEquals("missing field", annotation.getText());
	}

	@Test
	public void testOnProcessErrorWithNullItemUsesStepRecordType() {
		var repository = (AnnotationRepository) EasyMock.createMock(AnnotationRepository.class);
		var listener = new DwCProcessingExceptionProcessListener(repository);
		listener.beforeStep(stepExecution("importCoreFile"));
		var captor = EasyMock.<Annotation>newCapture();
		expect(repository.save(capture(captor))).andReturn(null);
		EasyMock.replay(repository);
		listener.onProcessError(null, new IllegalStateException("process failed"));
		EasyMock.verify(repository);
		var annotation = captor.getValue();
		assertEquals(RecordType.Taxon, annotation.getRecordType());
		assertEquals(AnnotationCode.BadData, annotation.getCode());
		assertEquals(AnnotationType.Error, annotation.getType());
		assertTrue(annotation.getValue().contains("unparsed item"));
		assertEquals("process failed", annotation.getText());
	}

	@Test
	public void testOnReadErrorWithMissingRecordCause() {
		var repository = (AnnotationRepository) EasyMock.createMock(AnnotationRepository.class);
		var listener = new DwCProcessingExceptionProcessListener(repository);
		listener.beforeStep(stepExecution("processReferenceFile"));
		var cause = DarwinCoreProcessingException.cannotFind("taxon:missing");
		var exception = new FlatFileParseException("parse failed", cause, "input", 3);
		var captor = EasyMock.<Annotation>newCapture();
		expect(repository.save(capture(captor))).andReturn(null);
		EasyMock.replay(repository);
		listener.onReadError(exception);
		EasyMock.verify(repository);
		var annotation = captor.getValue();
		assertEquals(RecordType.Reference, annotation.getRecordType());
		assertEquals(AnnotationCode.BadIdentifier, annotation.getCode());
		assertEquals("taxon:missing", annotation.getValue());
		assertEquals(AnnotationType.Error, annotation.getType());
		assertTrue(annotation.getText().contains("parse failed"));
	}

	@Test
	public void testOnReadErrorWithBindExceptionCause() {
		var repository = (AnnotationRepository) EasyMock.createMock(AnnotationRepository.class);
		var listener = new DwCProcessingExceptionProcessListener(repository);
		listener.beforeStep(stepExecution("processImageFile"));
		var cause = new BindException(new Object(), "target");
		var exception = new FlatFileParseException("parse failed", cause, "input", 4);
		var captor = EasyMock.<Annotation>newCapture();
		expect(repository.save(capture(captor))).andReturn(null);
		EasyMock.replay(repository);
		listener.onReadError(exception);
		EasyMock.verify(repository);
		var annotation = captor.getValue();
		assertEquals(RecordType.Image, annotation.getRecordType());
		assertEquals(AnnotationCode.BadField, annotation.getCode());
		assertNull(annotation.getValue());
	}

	@Test
	public void testOnReadErrorWithoutCauseSetsNoCode() {
		var repository = (AnnotationRepository) EasyMock.createMock(AnnotationRepository.class);
		var listener = new DwCProcessingExceptionProcessListener(repository);
		listener.beforeStep(stepExecution("processDistributionFile"));
		var exception = new FlatFileParseException("parse failed", "input", 5);
		var captor = EasyMock.<Annotation>newCapture();
		expect(repository.save(capture(captor))).andReturn(null);
		EasyMock.replay(repository);
		listener.onReadError(exception);
		EasyMock.verify(repository);
		var annotation = captor.getValue();
		assertEquals(RecordType.Distribution, annotation.getRecordType());
		assertNull(annotation.getCode());
		assertEquals(AnnotationType.Error, annotation.getType());
		assertEquals(exception.getMessage(), annotation.getText());
	}

}
