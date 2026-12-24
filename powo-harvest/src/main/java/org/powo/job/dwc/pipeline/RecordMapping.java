package org.powo.job.dwc.pipeline;

import org.powo.model.BaseData;

/**
 * Creates a record and maps its own Darwin Core fields onto it.
 */
public interface RecordMapping<T extends BaseData> extends RecordFieldMapper<T> {

	T newRecord();

}
