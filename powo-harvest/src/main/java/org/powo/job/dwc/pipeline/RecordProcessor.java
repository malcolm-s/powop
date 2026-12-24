package org.powo.job.dwc.pipeline;

/**
 * Processes one parsed Darwin Core record.
 */
@FunctionalInterface
public interface RecordProcessor<T> {

	T process(T record) throws Exception;

}
