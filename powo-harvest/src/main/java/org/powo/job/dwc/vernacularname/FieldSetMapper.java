/*
 * This is eMonocot, a global online biodiversity information resource.
 *
 * Copyright © 2011–2015 The Board of Trustees of the Royal Botanic Gardens, Kew and The University of Oxford
 *
 * eMonocot is free software: you can redistribute it and/or modify it under the terms of the
 * GNU Affero General Public License as published by the Free Software Foundation, either version 3
 * of the License, or (at your option) any later version.
 *
 * eMonocot is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even
 * the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Affero General Public License for more details.
 *
 * The complete text of the GNU Affero General Public License is in the source repository as the file
 * ‘COPYING’.  It is also available from <http://www.gnu.org/licenses/>.
 */
package org.powo.job.dwc.vernacularname;

import java.util.Locale;

import org.gbif.dwc.terms.DcTerm;
import org.gbif.dwc.terms.DwcTerm;
import org.gbif.dwc.terms.GbifTerm;
import org.gbif.dwc.terms.Term;
import org.powo.api.job.TermFactory;
import org.gbif.ecat.voc.LifeStage;
import org.gbif.ecat.voc.Sex;
import org.powo.job.dwc.read.OwnedEntityFieldSetMapper;
import org.powo.model.VernacularName;
import org.powo.model.constants.Location;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.convert.ConversionService;
import org.springframework.validation.BindException;

/**
 *
 * @author ben
 *
 */
public class FieldSetMapper extends OwnedEntityFieldSetMapper<VernacularName> {



	/**
	 *
	 */
	public FieldSetMapper(final ConversionService conversionService) {
		super(VernacularName.class, conversionService);
	}

	/**
	 *
	 */
	private Logger logger = LoggerFactory.getLogger(FieldSetMapper.class);

	@Override
	public final void mapField(final VernacularName object,
			final String fieldName, final String value) throws BindException {
		super.mapField(object, fieldName, value);

		Term term = TermFactory.findTerm(fieldName);
		logger.debug("Mapping " + fieldName + " " + " " + value + " to " + object);
		if (term instanceof DcTerm) {
			mapDcTerm(object, (DcTerm) term, value);
		}
		// DwcTerms
		if (term instanceof DwcTerm) {
			mapDwcTerm(object, (DwcTerm) term, value);
		}
		// Gbif Terms
		if (term instanceof GbifTerm) {
			mapGbifTerm(object, (GbifTerm) term, value);
		}
	}

	private void mapDcTerm(VernacularName object, DcTerm dcTerm, String value) {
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

	private void mapDwcTerm(VernacularName object, DwcTerm dwcTerm, String value) {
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

	private void mapGbifTerm(VernacularName object, GbifTerm gbifTerm, String value) {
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
