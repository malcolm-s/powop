package org.powo.job.dwc.measurementorfact;

import org.gbif.dwc.terms.DcTerm;
import org.gbif.dwc.terms.DwcTerm;
import org.gbif.dwc.terms.Term;
import org.joda.time.DateTime;
import org.powo.api.job.TermFactory;
import org.powo.job.dwc.pipeline.RecordMapping;
import org.powo.model.MeasurementOrFact;
import org.powo.model.constants.MeasurementUnit;
import org.springframework.core.convert.ConversionService;
import org.springframework.validation.BindException;

public class MeasurementOrFactMapper implements RecordMapping<MeasurementOrFact> {

	private final ConversionService conversionService;

	public MeasurementOrFactMapper(final ConversionService conversionService) {
		this.conversionService = conversionService;
	}

	@Override
	public MeasurementOrFact newRecord() {
		return new MeasurementOrFact();
	}

	@Override
	public void mapField(final MeasurementOrFact object, final String fieldName, final String value)
			throws BindException {
		var term = TermFactory.findTerm(fieldName);
		if (term instanceof DcTerm dcTerm) {
			mapDcTerm(object, dcTerm, value);
		}
		if (term instanceof DwcTerm dwcTerm) {
			mapDwcTerm(object, dwcTerm, value);
		}
	}

	private void mapDcTerm(MeasurementOrFact object, DcTerm dcTerm, String value) {
		switch (dcTerm) {
		case bibliographicCitation:
			object.setBibliographicCitation(value);
			break;
		case source:
			object.setSource(value);
			break;
		default:
			break;
		}
	}

	private void mapDwcTerm(MeasurementOrFact object, DwcTerm dwcTerm, String value) {
		switch (dwcTerm) {
		case measurementAccuracy:
			object.setMeasurementAccuracy(value);
			break;
		case measurementDeterminedBy:
			object.setMeasurementDeterminedBy(value);
			break;
		case measurementDeterminedDate:
			object.setMeasurementDeterminedDate(conversionService.convert(value, DateTime.class));
			break;
		case measurementMethod:
			object.setMeasurementMethod(value);
			break;
		case measurementRemarks:
			object.setMeasurementRemarks(value);
			break;
		case measurementType:
			object.setMeasurementType(conversionService.convert(value, Term.class));
			break;
		case measurementUnit:
			object.setMeasurementUnit(conversionService.convert(value, MeasurementUnit.class));
			break;
		case measurementValue:
			object.setMeasurementValue(value);
			break;
		case measurementID:
			object.setIdentifier(value);
			break;
		default:
			break;
		}
	}

}
