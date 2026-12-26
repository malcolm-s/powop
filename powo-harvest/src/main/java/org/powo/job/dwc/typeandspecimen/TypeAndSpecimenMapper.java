package org.powo.job.dwc.typeandspecimen;

import org.gbif.dwc.terms.DcTerm;
import org.gbif.dwc.terms.DwcTerm;
import org.gbif.dwc.terms.GbifTerm;
import org.gbif.ecat.voc.Rank;
import org.gbif.ecat.voc.Sex;
import org.gbif.ecat.voc.TypeStatus;
import org.powo.api.job.TermFactory;
import org.powo.job.dwc.pipeline.RecordMapping;
import org.powo.model.constants.TypeDesignationType;
import org.springframework.core.convert.ConversionService;
import org.springframework.validation.BindException;

public class TypeAndSpecimenMapper implements RecordMapping<TypeAndSpecimenRecord> {

	private final ConversionService conversionService;

	public TypeAndSpecimenMapper(final ConversionService conversionService) {
		this.conversionService = conversionService;
	}

	@Override
	public TypeAndSpecimenRecord newRecord() {
		return new TypeAndSpecimenRecord();
	}

	@Override
	public void mapField(final TypeAndSpecimenRecord object, final String fieldName, final String value)
			throws BindException {
		var term = TermFactory.findTerm(fieldName);
		if (term instanceof DcTerm dcTerm) {
			mapDcTerm(object, dcTerm, value);
		}
		if (term instanceof DwcTerm dwcTerm) {
			mapDwcTerm(object, dwcTerm, value);
		}
		if (term instanceof GbifTerm gbifTerm) {
			mapGbifTerm(object, gbifTerm, value);
		}
	}

	private void mapDcTerm(TypeAndSpecimenRecord object, DcTerm dcTerm, String value) {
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

	private void mapDwcTerm(TypeAndSpecimenRecord object, DwcTerm dwcTerm, String value) {
		switch (dwcTerm) {
		case catalogNumber:
			object.setCatalogNumber(value);
			break;
		case collectionCode:
			object.setCollectionCode(value);
			break;
		case decimalLatitude:
			object.setDecimalLatitude(conversionService.convert(value, Double.class));
			break;
		case decimalLongitude:
			object.setDecimalLongitude(conversionService.convert(value, Double.class));
			break;
		case institutionCode:
			object.setInstitutionCode(value);
			break;
		case locality:
			object.setLocality(value);
			break;
		case occurrenceID:
			object.setIdentifier(value);
			break;
		case recordedBy:
			object.setRecordedBy(value);
			break;
		default:
			mapDwcTermRemaining(object, dwcTerm, value);
		}
	}

	private void mapDwcTermRemaining(TypeAndSpecimenRecord object, DwcTerm dwcTerm, String value) {
		switch (dwcTerm) {
		case scientificName:
			object.setScientificName(value);
			break;
		case sex:
			object.setSex(conversionService.convert(value, Sex.class));
			break;
		case taxonRank:
			object.setTaxonRank(conversionService.convert(value, Rank.class));
			break;
		case typeStatus:
			object.setTypeStatus(conversionService.convert(value, TypeStatus.class));
			break;
		case verbatimEventDate:
			object.setVerbatimEventDate(value);
			break;
		case verbatimLatitude:
			object.setVerbatimLatitude(value);
			break;
		case verbatimLongitude:
			object.setVerbatimLongitude(value);
			break;
		default:
			break;
		}
	}

	private void mapGbifTerm(TypeAndSpecimenRecord object, GbifTerm gbifTerm, String value) {
		switch (gbifTerm) {
		case typeDesignatedBy:
			object.setTypeDesignatedBy(value);
			break;
		case typeDesignationType:
			object.setTypeDesignationType(conversionService.convert(value, TypeDesignationType.class));
			break;
		case verbatimLabel:
			object.setVerbatimLabel(value);
			break;
		default:
			break;
		}
	}

}
