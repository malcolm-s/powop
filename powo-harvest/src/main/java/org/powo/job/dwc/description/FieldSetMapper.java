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
package org.powo.job.dwc.description;

import java.util.Locale;
import java.util.SortedSet;
import java.util.TreeSet;

import org.gbif.dwc.terms.DcTerm;
import org.powo.api.job.TermFactory;
import org.powo.common.HtmlSanitizer;
import org.powo.job.dwc.read.OwnedEntityFieldSetMapper;
import org.powo.model.Description;
import org.powo.model.Reference;
import org.powo.model.constants.DescriptionType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.convert.ConversionService;
import org.springframework.core.convert.TypeDescriptor;
import org.springframework.validation.BindException;

public class FieldSetMapper extends OwnedEntityFieldSetMapper<Description> {

	public FieldSetMapper(final ConversionService conversionService) {
		super(Description.class, conversionService);
	}

	private Logger logger = LoggerFactory.getLogger(FieldSetMapper.class);

	@Override
	public final void mapField(final Description object,
			final String fieldName, final String value) throws BindException {
		super.mapField(object, fieldName, value);

		var term = TermFactory.findTerm(fieldName);
		logger.debug("Mapping " + fieldName + " " + " " + value + " to " + object);
		if (term instanceof DcTerm) {
			mapDcTerm(object, (DcTerm) term, value);
		}
	}

	private void mapDcTerm(final Description object, final DcTerm dcTerm, final String value) {
		switch (dcTerm) {
		case audience:
			object.setAudience(value);
			break;
		case creator:
			object.setCreator(value);
			break;
		case contributor:
			object.setContributor(value);
			break;
		case description:
			object.setDescription(HtmlSanitizer.sanitize(value));
			break;
		case identifier:
			object.setIdentifier(value);
			break;
		default:
			mapOtherDcTerm(object, dcTerm, value);
			break;
		}
	}

	private void mapOtherDcTerm(final Description object, final DcTerm dcTerm, final String value) {
		switch (dcTerm) {
		case language:
			object.setLanguage(conversionService.convert(value, Locale.class));
			break;
		case references:
			if (value.indexOf(",") != -1) {
				var values = value.split(",");
				for (var v : values) {
					addReference(object, v);
				}
			} else {
				addReference(object, value);
			}
			break;
		case source:
			object.setSource(value);
			break;
		case type:
			object.setTypes(convertDescriptionTypes(value));
			break;
		default:
			break;
		}
	}

	private SortedSet<DescriptionType> convertDescriptionTypes(String value) {
		var converted = conversionService.convert(value,
				TypeDescriptor.valueOf(String.class),
				TypeDescriptor.collection(SortedSet.class, TypeDescriptor.valueOf(DescriptionType.class)));
		var types = new TreeSet<DescriptionType>();
		if (converted instanceof Iterable<?> values) {
			for (var item : values) {
				types.add(DescriptionType.class.cast(item));
			}
		}
		return types;
	}

	private void addReference(Description object, String value) {
		var reference = new Reference();
		reference.setIdentifier(value);
		object.getReferences().add(reference);
	}
}
