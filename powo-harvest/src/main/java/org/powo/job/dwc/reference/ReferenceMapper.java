package org.powo.job.dwc.reference;

import java.util.Locale;

import org.gbif.dwc.terms.DcTerm;
import org.gbif.dwc.terms.DwcTerm;
import org.powo.api.job.TermFactory;
import org.powo.common.HtmlSanitizer;
import org.powo.job.dwc.pipeline.RecordMapping;
import org.powo.model.Reference;
import org.powo.model.constants.ReferenceType;
import org.springframework.core.convert.ConversionService;
import org.springframework.validation.BindException;

public class ReferenceMapper implements RecordMapping<Reference> {

	private final ConversionService conversionService;

	public ReferenceMapper(final ConversionService conversionService) {
		this.conversionService = conversionService;
	}

	@Override
	public Reference newRecord() {
		return new Reference();
	}

	@Override
	public void mapField(final Reference object, final String fieldName, final String value) throws BindException {
		var term = TermFactory.findTerm(fieldName);
		if (term instanceof DcTerm dcTerm) {
			mapDcTerm(object, dcTerm, value);
		}
		if (term instanceof DwcTerm dwcTerm && dwcTerm == DwcTerm.taxonRemarks) {
			object.setTaxonRemarks(value);
		}
	}

	private void mapDcTerm(Reference object, DcTerm dcTerm, String value) {
		switch (dcTerm) {
		case bibliographicCitation:
			object.setBibliographicCitation(HtmlSanitizer.sanitize(value));
			break;
		case creator:
			object.setCreator(value);
			break;
		case date:
			object.setDate(value);
			break;
		case description:
			object.setDescription(value);
			break;
		case identifier:
			object.setIdentifier(value);
			break;
		case language:
			object.setLanguage(conversionService.convert(value, Locale.class));
			break;
		case relation:
			object.setUri(value);
			break;
		case source:
			object.setSource(value);
			break;
		default:
			mapDcTermRemaining(object, dcTerm, value);
		}
	}

	private void mapDcTermRemaining(Reference object, DcTerm dcTerm, String value) {
		switch (dcTerm) {
		case subject:
			object.setSubject(value);
			break;
		case title:
			object.setTitle(HtmlSanitizer.sanitize(value));
			break;
		case type:
			object.setType(conversionService.convert(value, ReferenceType.class));
			break;
		default:
			break;
		}
	}

}
