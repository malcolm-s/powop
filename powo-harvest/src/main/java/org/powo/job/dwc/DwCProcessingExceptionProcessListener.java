package org.powo.job.dwc;

import org.powo.job.dwc.exception.DarwinCoreProcessingException;
import org.powo.job.dwc.pipeline.DarwinCoreRecord;
import org.powo.model.BaseData;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.batch.core.configuration.annotation.StepScope;
import org.springframework.batch.core.listener.ItemProcessListener;
import org.springframework.batch.core.listener.ItemReadListener;
import org.springframework.batch.core.listener.ItemWriteListener;
import org.springframework.batch.infrastructure.item.Chunk;
import org.springframework.batch.infrastructure.item.file.FlatFileParseException;
import org.springframework.stereotype.Component;

/**
 * Logs read, process and write errors in a harvest step.
 */
@Component("processingExceptionProcessListener")
@StepScope
public class DwCProcessingExceptionProcessListener implements ItemProcessListener<DarwinCoreRecord, BaseData>,
		ItemReadListener<DarwinCoreRecord>, ItemWriteListener<BaseData> {

	private static final Logger logger = LoggerFactory.getLogger(DwCProcessingExceptionProcessListener.class);

	@Override
	public void beforeProcess(final DarwinCoreRecord item) {
	}

	@Override
	public void afterProcess(final DarwinCoreRecord item, final BaseData result) {
	}

	@Override
	public final void onProcessError(final DarwinCoreRecord item, final Exception e) {
		if (e instanceof DarwinCoreProcessingException) {
			logger.error("DarwinCoreProcessing error {}", e.getMessage());
			return;
		}
		logger.error("Process error for {}: {}",
				item == null ? "unparsed item" : item.getIdentifier(), e.getMessage(), e);
	}

	@Override
	public void afterRead(final DarwinCoreRecord record) {
	}

	@Override
	public void beforeRead() {
	}

	@Override
	public final void onReadError(final Exception e) {
		if (e instanceof FlatFileParseException parseException) {
			if (parseException.getCause() != null) {
				logger.error("Read error at line {} - {}", parseException.getLineNumber(),
						parseException.getCause().getMessage());
			} else {
				logger.error("Read error at line {} - {}", parseException.getLineNumber(),
						parseException.getMessage());
			}
		} else {
			logger.error("Read error", e);
		}
	}

	@Override
	public void beforeWrite(Chunk<? extends BaseData> items) {
	}

	@Override
	public void afterWrite(Chunk<? extends BaseData> items) {
	}

	@Override
	public void onWriteError(Exception exception, Chunk<? extends BaseData> items) {
		logger.error(exception.getLocalizedMessage(), exception);
	}

}
