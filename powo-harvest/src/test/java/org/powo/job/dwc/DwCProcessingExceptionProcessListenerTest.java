package org.powo.job.dwc;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;
import org.powo.job.dwc.description.DescriptionRecord;
import org.powo.job.dwc.exception.DarwinCoreProcessingException;
import org.slf4j.LoggerFactory;
import org.springframework.batch.infrastructure.item.file.FlatFileParseException;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;

public class DwCProcessingExceptionProcessListenerTest {

	private ListAppender<ILoggingEvent> attach() {
		var logger = (Logger) LoggerFactory.getLogger(DwCProcessingExceptionProcessListener.class);
		var appender = new ListAppender<ILoggingEvent>();
		appender.start();
		logger.addAppender(appender);
		return appender;
	}

	private void detach(ListAppender<ILoggingEvent> appender) {
		var logger = (Logger) LoggerFactory.getLogger(DwCProcessingExceptionProcessListener.class);
		logger.detachAppender(appender);
		appender.stop();
	}

	private String messages(ListAppender<ILoggingEvent> appender) {
		return appender.list.stream().map(ILoggingEvent::getFormattedMessage)
				.collect(Collectors.joining("\n"));
	}

	@Test
	public void testOnProcessErrorLogsDarwinCoreError() {
		var listener = new DwCProcessingExceptionProcessListener();
		var description = new DescriptionRecord();
		description.setIdentifier("desc:1");
		var exception = DarwinCoreProcessingException.requiredField("missing field");
		var appender = attach();
		try {
			listener.onProcessError(description, exception);
			assertTrue(messages(appender).contains("DarwinCoreProcessing error missing field"));
		} finally {
			detach(appender);
		}
	}

	@Test
	public void testOnProcessErrorWithNullItemLogsProcessError() {
		var listener = new DwCProcessingExceptionProcessListener();
		var appender = attach();
		try {
			listener.onProcessError(null, new IllegalStateException("process failed"));
			var text = messages(appender);
			assertTrue(text.contains("unparsed item"));
			assertTrue(text.contains("process failed"));
		} finally {
			detach(appender);
		}
	}

	@Test
	public void testOnReadErrorLogsLineAndCause() {
		var listener = new DwCProcessingExceptionProcessListener();
		var cause = DarwinCoreProcessingException.cannotFind("taxon:missing");
		var exception = new FlatFileParseException("parse failed", cause, "input", 3);
		var appender = attach();
		try {
			listener.onReadError(exception);
			var text = messages(appender);
			assertTrue(text.contains("Read error at line 3"));
			assertTrue(text.contains("Cannot find a taxon with identifier taxon:missing"));
		} finally {
			detach(appender);
		}
	}

	@Test
	public void testOnReadErrorWithoutCauseLogsLineAndMessage() {
		var listener = new DwCProcessingExceptionProcessListener();
		var exception = new FlatFileParseException("parse failed", "input", 5);
		var appender = attach();
		try {
			listener.onReadError(exception);
			var text = messages(appender);
			assertTrue(text.contains("Read error at line 5"));
			assertTrue(text.contains("parse failed"));
		} finally {
			detach(appender);
		}
	}

}
