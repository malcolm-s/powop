package org.powo.job.dwc.pipeline;

import java.util.HashMap;
import java.util.Map;

import com.google.common.base.Strings;

import org.gbif.dwc.terms.DcTerm;
import org.gbif.dwc.terms.DwcTerm;
import org.powo.api.job.TermFactory;
import org.powo.job.dwc.exception.RequiredFieldException;
import org.powo.model.BaseData;
import org.powo.model.NonOwned;
import org.powo.model.Owned;
import org.powo.model.Taxon;
import org.springframework.batch.infrastructure.item.file.mapping.FieldSetMapper;
import org.springframework.batch.infrastructure.item.file.transform.FieldSet;
import org.springframework.core.convert.ConversionService;
import org.springframework.validation.BindException;

/**
 * Generic mapper for any Darwin Core record. It maps the common terms, the
 * taxon link and then delegates to the record specific mapping.
 */
public class DwcaRecordMapper<T extends BaseData> implements FieldSetMapper<T> {

	private final RecordMapping<T> mapping;

	private final ConversionService conversionService;

	private final String[] fieldNames;

	private final Map<String, String> defaultValues;

	public DwcaRecordMapper(RecordMapping<T> mapping, ConversionService conversionService,
			String[] fieldNames, Map<String, String> defaultValues) {
		this.mapping = mapping;
		this.conversionService = conversionService;
		this.fieldNames = fieldNames == null ? new String[0] : fieldNames;
		this.defaultValues = defaultValues == null ? new HashMap<>() : defaultValues;
	}

	@Override
	public T mapFieldSet(FieldSet fieldSet) throws BindException {
		var object = mapping.newRecord();
		for (var entry : defaultValues.entrySet()) {
			mapField(object, entry.getKey(), entry.getValue());
		}
		for (var i = 0; i < fieldNames.length; i++) {
			mapFieldWithDefault(object, fieldNames[i], fieldSet.readString(i));
		}
		return object;
	}

	private void mapFieldWithDefault(T object, String fieldName, String value) throws BindException {
		if (fieldName.indexOf(' ') == -1) {
			mapField(object, fieldName, value);
			return;
		}
		var separator = fieldName.indexOf(' ');
		var name = fieldName.substring(0, separator);
		var defaultValue = fieldName.substring(separator + 1);
		if (Strings.isNullOrEmpty(value)) {
			mapField(object, name, defaultValue);
		} else {
			mapField(object, name, value);
		}
	}

	public void mapField(T object, String fieldName, String value) throws BindException {
		var term = TermFactory.findTerm(fieldName);
		if (term instanceof DcTerm dcTerm) {
			mapCommonField(object, dcTerm, value);
		}
		if (DwcTerm.taxonID.equals(term)) {
			mapTaxonIdentifier(object, value);
		}
		mapping.mapField(object, fieldName, value);
	}

	private void mapCommonField(T object, DcTerm term, String value) {
		switch (term) {
		case accessRights:
			object.setAccessRights(value);
			break;
		case created:
			object.setCreated(conversionService.convert(value, org.joda.time.DateTime.class));
			break;
		case license:
			object.setLicense(value);
			break;
		case modified:
			object.setModified(conversionService.convert(value, org.joda.time.DateTime.class));
			break;
		case rights:
			object.setRights(value);
			break;
		case rightsHolder:
			object.setRightsHolder(value);
			break;
		default:
			break;
		}
	}

	private void mapTaxonIdentifier(T object, String value) {
		if (object instanceof Owned owned) {
			if (Strings.isNullOrEmpty(value)) {
				throw new RequiredFieldException("Missing taxon identifier", object);
			}
			var taxon = new Taxon();
			taxon.setIdentifier(value);
			owned.setTaxon(taxon);
		} else if (object instanceof NonOwned nonOwned) {
			if (Strings.isNullOrEmpty(value)) {
				throw new RequiredFieldException("Missing taxon identifier", object);
			}
			var taxon = new Taxon();
			taxon.setIdentifier(value);
			nonOwned.getTaxa().add(taxon);
		}
	}

}
