package org.powo.job.dwc.exception;

import org.powo.model.constants.AnnotationCode;
import org.powo.model.constants.AnnotationType;
import org.powo.model.constants.RecordType;

/**
 * A problem with one Darwin Core record, reported as an annotation.
 */
public final class DarwinCoreProcessingException extends RuntimeException {

	private static final long serialVersionUID = 5761352758463935293L;

	private final AnnotationCode code;

	private final AnnotationType type;

	private final RecordType recordType;

	private final String value;

	private DarwinCoreProcessingException(String message, AnnotationCode code, AnnotationType type,
			RecordType recordType, String value) {
		super(message);
		this.code = code;
		this.type = type;
		this.recordType = recordType;
		this.value = value;
	}

	public static DarwinCoreProcessingException requiredField(String message, RecordType recordType,
			String value) {
		return new DarwinCoreProcessingException(message, AnnotationCode.BadField, AnnotationType.Error,
				recordType, value);
	}

	public static DarwinCoreProcessingException requiredField(String message, RecordType recordType,
			long lineNumber) {
		return requiredField(message, recordType, Long.toString(lineNumber));
	}

	public static DarwinCoreProcessingException cannotFind(String identifier) {
		return new DarwinCoreProcessingException("Cannot find a taxon with identifier " + identifier,
				AnnotationCode.BadIdentifier, AnnotationType.Error, RecordType.Taxon, identifier);
	}

	public static DarwinCoreProcessingException noIdentifier() {
		return new DarwinCoreProcessingException("Taxon has no identifier", AnnotationCode.BadField,
				AnnotationType.Error, RecordType.Taxon, "identifier");
	}

	public static DarwinCoreProcessingException invalidValues(String message, RecordType recordType,
			long lineNumber) {
		return new DarwinCoreProcessingException(message, AnnotationCode.BadField, AnnotationType.Error,
				recordType, Long.toString(lineNumber));
	}

	public static DarwinCoreProcessingException wrongAuthority(String message, RecordType recordType,
			long lineNumber) {
		return new DarwinCoreProcessingException(message, AnnotationCode.WrongAuthority, AnnotationType.Error,
				recordType, Long.toString(lineNumber));
	}

	public AnnotationCode getCode() {
		return code;
	}

	public AnnotationType getType() {
		return type;
	}

	public RecordType getRecordType() {
		return recordType;
	}

	public String getValue() {
		return value;
	}

}
