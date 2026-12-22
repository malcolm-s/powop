package org.powo.model.constants;

/**
 * The content types that a resource can import from a Darwin Core archive.
 *
 * A resource that lists a content type as skipped does not run its step.
 * The job parameter names and modes match the harvest job configuration.
 */
public enum ContentType {
	Concept("term.processing.mode", "IMPORT_TERMS", "SKIP_TERMS"),
	Description("description.processing.mode", "IMPORT_DESCRIPTIONS", "SKIP_DESCRIPTIONS"),
	Distribution("distribution.processing.mode", "IMPORT_DISTRIBUTION", "SKIP_DISTRIBUTION"),
	Identification("identification.processing.mode", "IMPORT_IDENTIFICATION", "SKIP_IDENTIFICATIONS"),
	Identifier("identifier.processing.mode", "IMPORT_IDENTIFIERS", "SKIP_IDENTIFIERS"),
	Image("image.processing.mode", "IMPORT_IMAGES", "SKIP_IMAGES"),
	MeasurementOrFact("measurementOrFact.processing.mode", "IMPORT_MEASUREMENT_OR_FACT", "SKIP_MEASUREMENT_OR_FACT"),
	Reference("reference.processing.mode", "IMPORT_REFERENCES", "SKIP_REFERENCES"),
	TypeAndSpecimen("typeAndSpecimen.processing.mode", "IMPORT_TYPE_AND_SPECIMEN", "SKIP_TYPE_AND_SPECIMEN"),
	VernacularName("vernacularName.processing.mode", "IMPORT_VERNACULAR_NAME", "SKIP_VERNACULAR_NAME");

	private final String jobParameter;
	private final String importMode;
	private final String skipMode;

	private ContentType(String jobParameter, String importMode, String skipMode) {
		this.jobParameter = jobParameter;
		this.importMode = importMode;
		this.skipMode = skipMode;
	}

	public String getJobParameter() {
		return jobParameter;
	}

	public String getImportMode() {
		return importMode;
	}

	public String getSkipMode() {
		return skipMode;
	}
}
