package org.powo.job.dwc.pipeline;

import org.powo.model.OwnedEntity;

/**
 * Type specific behaviour for an owned entity.
 */
public interface OwnedRecordHandler<T extends OwnedEntity, R extends OwnedRecord> {

	T find(String identifier);

	void validate(R record);

	T create(R record);

	void update(T persisted, R record);

}
