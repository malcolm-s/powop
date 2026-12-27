package org.powo.job.dwc.pipeline;

/**
 * A pending link between a reference and a taxon.
 */
public record ReferenceLink(String referenceIdentifier, String taxonIdentifier) {
}
