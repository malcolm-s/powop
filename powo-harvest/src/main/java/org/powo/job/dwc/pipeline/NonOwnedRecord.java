package org.powo.job.dwc.pipeline;

import java.util.List;

/**
 * A record that can be linked to one or more taxa.
 */
public interface NonOwnedRecord extends DarwinCoreRecord {

	List<String> getTaxonIdentifiers();

}
