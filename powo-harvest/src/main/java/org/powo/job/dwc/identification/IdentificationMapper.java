package org.powo.job.dwc.identification;

import org.gbif.dwc.terms.DwcTerm;
import org.joda.time.DateTime;
import org.powo.api.job.TermFactory;
import org.powo.job.dwc.pipeline.RecordMapping;
import org.powo.model.Identification;
import org.springframework.core.convert.ConversionService;
import org.springframework.validation.BindException;

public class IdentificationMapper implements RecordMapping<Identification> {

	private final ConversionService conversionService;

	public IdentificationMapper(final ConversionService conversionService) {
		this.conversionService = conversionService;
	}

	@Override
	public Identification newRecord() {
		return new Identification();
	}

	@Override
	public void mapField(final Identification identification, final String fieldName, final String value)
			throws BindException {
		var term = TermFactory.findTerm(fieldName);
		if (term instanceof DwcTerm dwcTerm) {
			switch (dwcTerm) {
			case identificationQualifier:
				identification.setIdentificationQualifier(value);
				break;
			case typeStatus:
				identification.setTypeStatus(value);
				break;
			case identifiedBy:
				identification.setIdentifiedBy(value);
				break;
			case dateIdentified:
				identification.setDateIdentified(conversionService.convert(value, DateTime.class));
				break;
			case identificationReferences:
				identification.setIdentificationReferences(value);
				break;
			case identificationVerificationStatus:
				identification.setIdentificationVerificationStatus(value);
				break;
			case identificationRemarks:
				identification.setIdentificationRemarks(value);
				break;
			case identificationID:
				identification.setIdentifier(value);
				break;
			default:
				break;
			}
		}
	}

}
