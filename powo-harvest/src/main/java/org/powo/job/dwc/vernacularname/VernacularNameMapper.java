package org.powo.job.dwc.vernacularname;

import java.util.Locale;

import org.gbif.dwc.terms.DcTerm;
import org.gbif.dwc.terms.DwcTerm;
import org.gbif.dwc.terms.GbifTerm;
import org.gbif.ecat.voc.LifeStage;
import org.gbif.ecat.voc.Sex;
import org.powo.api.job.TermFactory;
import org.powo.job.dwc.pipeline.RecordMapping;
import org.powo.model.constants.Location;
import org.springframework.core.convert.ConversionService;
import org.springframework.validation.BindException;

public class VernacularNameMapper implements RecordMapping<VernacularNameRecord> {

	private final ConversionService conversionService;

	public VernacularNameMapper(final ConversionService conversionService) {
		this.conversionService = conversionService;
	}

	@Override
	public VernacularNameRecord newRecord() {
		return new VernacularNameRecord();
	}

	@Override
	public void mapField(final VernacularNameRecord object, final String fieldName, final String value)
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

	private void mapDcTerm(VernacularNameRecord object, DcTerm dcTerm, String value) {
		switch (dcTerm) {
		case identifier:
			object.setIdentifier(value);
			break;
		case language:
			object.setLanguage(new Locale(value));
			break;
		case source:
			object.setSource(value);
			break;
		case temporal:
			object.setTemporal(value);
			break;
		default:
			break;
		}
	}

	private void mapDwcTerm(VernacularNameRecord object, DwcTerm dwcTerm, String value) {
		switch (dwcTerm) {
		case countryCode:
			object.setCountryCode(value);
			break;
		case lifeStage:
			object.setLifeStage(LifeStage.valueOf(value));
			break;
		case locality:
			object.setLocality(value);
			break;
		case locationID:
			object.setLocation(conversionService.convert(value, Location.class));
			break;
		case sex:
			object.setSex(Sex.valueOf(value));
			break;
		case taxonRemarks:
			object.setTaxonRemarks(value);
			break;
		case vernacularName:
			object.setVernacularName(value);
			break;
		default:
			break;
		}
	}

	private void mapGbifTerm(VernacularNameRecord object, GbifTerm gbifTerm, String value) {
		switch (gbifTerm) {
		case organismPart:
			object.setOrganismPart(value);
			break;
		case isPlural:
			object.setPlural(conversionService.convert(value, Boolean.class));
			break;
		case isPreferredName:
			object.setPreferredName(conversionService.convert(value, Boolean.class));
			break;
		default:
			break;
		}
	}

}
