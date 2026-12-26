package org.powo.job.dwc.reference;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.powo.job.dwc.pipeline.CommonFields;
import org.powo.job.dwc.pipeline.NonOwnedRecord;
import org.powo.model.constants.RecordType;
import org.powo.model.constants.ReferenceType;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public final class ReferenceRecord implements NonOwnedRecord {

	private final CommonFields commonFields = new CommonFields();

	private final List<String> taxonIdentifiers = new ArrayList<>();

	private String identifier;

	private String bibliographicCitation;

	private String creator;

	private String date;

	private String description;

	private Locale language;

	private String source;

	private String subject;

	private String taxonRemarks;

	private String title;

	private ReferenceType type;

	private String uri;

	@Override
	public RecordType recordType() {
		return RecordType.Reference;
	}

}
