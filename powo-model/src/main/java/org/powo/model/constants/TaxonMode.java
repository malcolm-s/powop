package org.powo.model.constants;

/**
 * The taxon handling mode for a resource.
 *
 * The declaration order is the run order: NAMES before TAXONOMY before NONE.
 * NONE resources only import content for taxa that already exist.
 */
public enum TaxonMode {
	NAMES("IMPORT_NAMES"),
	TAXONOMY("IMPORT_TAXONOMY"),
	NONE("SKIP_TAXA");

	private final String processingMode;

	private TaxonMode(String processingMode) {
		this.processingMode = processingMode;
	}

	public String getProcessingMode() {
		return processingMode;
	}
}
