package org.powo.job.dwc.pipeline;

import java.util.List;

import org.powo.model.BaseData;
import org.powo.model.NonOwned;
import org.powo.model.constants.RecordType;

/**
 * Type specific behaviour for a non owned entity.
 */
public interface NonOwnedRecordHandler<T extends BaseData & NonOwned> {

	RecordType recordType();

	boolean filter(T record);

	String lookupKey(T record);

	List<String> bindKeys(T record);

	T findPersisted(T record);

	void persist(T record);

	void update(T persisted, T incoming);

}
