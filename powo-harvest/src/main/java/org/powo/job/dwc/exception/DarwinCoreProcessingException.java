package org.powo.job.dwc.exception;

/**
 * A problem with one Darwin Core record.
 */
public final class DarwinCoreProcessingException extends RuntimeException {

	private static final long serialVersionUID = 5761352758463935293L;

	private DarwinCoreProcessingException(String message) {
		super(message);
	}

	public static DarwinCoreProcessingException requiredField(String message) {
		return new DarwinCoreProcessingException(message);
	}

	public static DarwinCoreProcessingException cannotFind(String identifier) {
		return new DarwinCoreProcessingException("Cannot find a taxon with identifier " + identifier);
	}

	public static DarwinCoreProcessingException noIdentifier() {
		return new DarwinCoreProcessingException("Taxon has no identifier");
	}

	public static DarwinCoreProcessingException invalidValues(String message) {
		return new DarwinCoreProcessingException(message);
	}

	public static DarwinCoreProcessingException wrongAuthority(String message) {
		return new DarwinCoreProcessingException(message);
	}

}
