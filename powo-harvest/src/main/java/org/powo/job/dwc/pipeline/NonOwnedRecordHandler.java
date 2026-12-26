package org.powo.job.dwc.pipeline;

import java.util.List;

import org.powo.model.BaseData;
import org.powo.model.NonOwned;
import org.powo.model.Taxon;

/**
 * Type specific behaviour for a non owned entity.
 */
public interface NonOwnedRecordHandler<T extends BaseData & NonOwned, R extends NonOwnedRecord> {

	boolean filter(R record);

	String lookupKey(R record);

	List<String> bindKeys(R record);

	T findPersisted(R record);

	T create(R record);

	void update(T persisted, R record);

	default void linkTaxon(T entity, Taxon taxon) {
		entity.getTaxa().add(taxon);
	}

}
