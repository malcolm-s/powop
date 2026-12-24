package org.powo.job.dwc.pipeline;

import org.springframework.validation.BindException;

/**
 * Maps one Darwin Core field onto a record.
 */
@FunctionalInterface
public interface RecordFieldMapper<T> {

	void mapField(T object, String fieldName, String value) throws BindException;

}
