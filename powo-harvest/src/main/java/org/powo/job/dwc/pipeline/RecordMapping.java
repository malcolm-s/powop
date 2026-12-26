package org.powo.job.dwc.pipeline;

/**
 * Creates a record and maps its own Darwin Core fields onto it.
 */
public interface RecordMapping<T extends DarwinCoreRecord> extends RecordFieldMapper<T> {

	T newRecord();

}
