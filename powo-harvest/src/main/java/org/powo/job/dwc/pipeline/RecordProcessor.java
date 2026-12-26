package org.powo.job.dwc.pipeline;

import org.powo.model.BaseData;

/**
 * Processes one parsed Darwin Core record and returns the entity to write.
 */
@FunctionalInterface
public interface RecordProcessor<T extends DarwinCoreRecord> {

	BaseData process(T record) throws Exception;

}
