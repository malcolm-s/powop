package org.powo.job.dwc.pipeline;

import org.powo.model.OwnedEntity;
import org.powo.model.constants.RecordType;

/**
 * Type specific behaviour for an owned entity.
 */
public interface OwnedRecordHandler<T extends OwnedEntity> {

	RecordType recordType();

	T find(String identifier);

	void validate(T record);

	void create(T record);

	void update(T persisted, T incoming);

}
