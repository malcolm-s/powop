package org.powo.job.dwc.pipeline;

/**
 * A parsed Darwin Core row. Records hold plain data and are not entities.
 */
public interface DarwinCoreRecord {

	String getIdentifier();

	void setIdentifier(String identifier);

	CommonFields getCommonFields();

}
