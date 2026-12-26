package org.powo.job.dwc.pipeline;

/**
 * A record that belongs to one taxon.
 */
public interface OwnedRecord extends DarwinCoreRecord {

	String getTaxonIdentifier();

	void setTaxonIdentifier(String taxonIdentifier);

}
