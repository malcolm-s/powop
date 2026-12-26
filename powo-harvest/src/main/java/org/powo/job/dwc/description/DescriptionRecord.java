package org.powo.job.dwc.description;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.SortedSet;

import org.powo.job.dwc.pipeline.CommonFields;
import org.powo.job.dwc.pipeline.OwnedRecord;
import org.powo.model.constants.DescriptionType;
import org.powo.model.constants.RecordType;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public final class DescriptionRecord implements OwnedRecord {

	private final CommonFields commonFields = new CommonFields();

	private String identifier;

	private String taxonIdentifier;

	private String description;

	private String creator;

	private String contributor;

	private String audience;

	private Locale language;

	private String source;

	private SortedSet<DescriptionType> types;

	private final List<String> referenceIdentifiers = new ArrayList<>();

	@Override
	public RecordType recordType() {
		return RecordType.Description;
	}

}
