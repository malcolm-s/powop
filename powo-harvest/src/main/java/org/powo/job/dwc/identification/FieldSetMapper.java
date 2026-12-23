package org.powo.job.dwc.identification;

import org.gbif.dwc.terms.DwcTerm;
import org.joda.time.DateTime;
import org.powo.api.job.TermFactory;
import org.powo.job.dwc.read.OwnedEntityFieldSetMapper;
import org.powo.model.Identification;
import org.springframework.core.convert.ConversionService;
import org.springframework.validation.BindException;

public class FieldSetMapper extends OwnedEntityFieldSetMapper<Identification> {

	public FieldSetMapper(final ConversionService conversionService) {
		super(Identification.class, conversionService);
	}

	@Override
	public final void mapField(final Identification identification, final String fieldName,
			final String value) throws BindException {
		super.mapField(identification, fieldName, value);
		var term = TermFactory.findTerm(fieldName);
		if (term instanceof DwcTerm) {
			var dwcTerm = (DwcTerm) term;
			switch(dwcTerm) {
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