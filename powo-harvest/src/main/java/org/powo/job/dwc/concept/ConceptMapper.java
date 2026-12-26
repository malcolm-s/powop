package org.powo.job.dwc.concept;

import org.gbif.dwc.terms.DcTerm;
import org.powo.api.job.SkosTerm;
import org.powo.api.job.TermFactory;
import org.powo.common.HtmlSanitizer;
import org.powo.job.dwc.pipeline.RecordMapping;
import org.springframework.validation.BindException;

public class ConceptMapper implements RecordMapping<ConceptRecord> {

	public ConceptMapper() {
	}

	@Override
	public ConceptRecord newRecord() {
		return new ConceptRecord();
	}

	@Override
	public void mapField(final ConceptRecord object, final String fieldName, final String value)
			throws BindException {
		var term = TermFactory.findTerm(fieldName);
		if (term instanceof DcTerm dcTerm) {
			switch (dcTerm) {
			case creator:
				object.setCreator(HtmlSanitizer.sanitize(value));
				break;
			case identifier:
				object.setIdentifier(value);
				break;
			case source:
				object.setSourceIdentifier(value);
				break;
			default:
				break;
			}
		}
		if (term instanceof SkosTerm skosTerm) {
			switch (skosTerm) {
			case altLabel:
				object.setAltLabel(HtmlSanitizer.sanitize(value));
				break;
			case definition:
				object.setDefinition(HtmlSanitizer.sanitize(value));
				break;
			case prefLabel:
				object.setPrefLabel(HtmlSanitizer.sanitize(value));
				break;
			case prefSymbol:
				object.setPrefSymbolIdentifier(value);
				break;
			default:
				break;
			}
		}
	}

}
