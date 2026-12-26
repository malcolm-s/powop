package org.powo.job.dwc.description;

import java.util.Locale;
import java.util.SortedSet;
import java.util.TreeSet;

import org.gbif.dwc.terms.DcTerm;
import org.powo.api.job.TermFactory;
import org.powo.common.HtmlSanitizer;
import org.powo.job.dwc.pipeline.RecordMapping;
import org.powo.model.constants.DescriptionType;
import org.springframework.core.convert.ConversionService;
import org.springframework.core.convert.TypeDescriptor;
import org.springframework.validation.BindException;

public class DescriptionMapper implements RecordMapping<DescriptionRecord> {

	private final ConversionService conversionService;

	public DescriptionMapper(final ConversionService conversionService) {
		this.conversionService = conversionService;
	}

	@Override
	public DescriptionRecord newRecord() {
		return new DescriptionRecord();
	}

	@Override
	public void mapField(final DescriptionRecord object, final String fieldName, final String value)
			throws BindException {
		var term = TermFactory.findTerm(fieldName);
		if (term instanceof DcTerm dcTerm) {
			mapDcTerm(object, dcTerm, value);
		}
	}

	private void mapDcTerm(final DescriptionRecord object, final DcTerm dcTerm, final String value) {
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

	private void mapOtherDcTerm(final DescriptionRecord object, final DcTerm dcTerm, final String value) {
		switch (dcTerm) {
		case language:
			object.setLanguage(conversionService.convert(value, Locale.class));
			break;
		case references:
			if (value.indexOf(",") != -1) {
				for (var v : value.split(",")) {
					object.getReferenceIdentifiers().add(v);
				}
			} else {
				object.getReferenceIdentifiers().add(value);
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
		var converted = conversionService.convert(value, TypeDescriptor.valueOf(String.class),
				TypeDescriptor.collection(SortedSet.class, TypeDescriptor.valueOf(DescriptionType.class)));
		if (converted == null) {
			return null;
		}
		var types = new TreeSet<DescriptionType>();
		for (var item : (Iterable<?>) converted) {
			types.add(DescriptionType.class.cast(item));
		}
		return types;
	}

}
