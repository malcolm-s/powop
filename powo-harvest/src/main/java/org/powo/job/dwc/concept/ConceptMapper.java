package org.powo.job.dwc.concept;

import org.gbif.dwc.terms.DcTerm;
import org.powo.api.job.SkosTerm;
import org.powo.api.job.TermFactory;
import org.powo.common.HtmlSanitizer;
import org.powo.job.dwc.pipeline.RecordMapping;
import org.powo.model.Concept;
import org.powo.model.Image;
import org.powo.model.Reference;
import org.springframework.validation.BindException;

public class ConceptMapper implements RecordMapping<Concept> {

	public ConceptMapper() {
	}

	@Override
	public Concept newRecord() {
		return new Concept();
	}

	@Override
	public void mapField(final Concept object, final String fieldName, final String value) throws BindException {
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
				addReference(object, value);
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
				addImage(object, value);
				break;
			default:
				break;
			}
		}
	}

	private void addReference(Concept object, String value) {
		var reference = new Reference();
		reference.setIdentifier(value);
		object.setSource(reference);
	}

	private void addImage(Concept object, String value) {
		var image = new Image();
		image.setIdentifier(value);
		object.setPrefSymbol(image);
	}

}
