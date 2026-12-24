package org.powo.job.dwc.pipeline;

import org.powo.harvest.common.ChunkPerformanceLoggingListener;
import org.powo.job.dwc.DwCProcessingExceptionProcessListener;

/**
 * Groups the listeners that every import step needs.
 */
public record ImportStepListeners(DwCProcessingExceptionProcessListener exceptionListener,
		ChunkPerformanceLoggingListener performanceListener) {
}
