package org.powo.job.dwc.identifier;

import org.powo.job.dwc.pipeline.CommonFields;
import org.powo.job.dwc.pipeline.OwnedRecord;
import org.powo.model.constants.RecordType;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public final class IdentifierRecord implements OwnedRecord {

	private final CommonFields commonFields = new CommonFields();

	private String identifier;

	private String taxonIdentifier;

	private String format;

	private String subject;

	private String title;

	@Override
	public RecordType recordType() {
		return RecordType.Identifier;
	}

}
