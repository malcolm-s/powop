package org.powo.job.dwc.pipeline;

import org.powo.model.constants.RecordType;

/**
 * A parsed Darwin Core row. Records hold plain data and are not entities.
 */
public interface DarwinCoreRecord {

	RecordType recordType();

	String getIdentifier();

	void setIdentifier(String identifier);

	CommonFields getCommonFields();

}
