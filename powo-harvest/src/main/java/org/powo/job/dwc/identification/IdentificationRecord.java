package org.powo.job.dwc.identification;

import org.joda.time.DateTime;
import org.powo.job.dwc.pipeline.CommonFields;
import org.powo.job.dwc.pipeline.OwnedRecord;
import org.powo.model.constants.RecordType;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public final class IdentificationRecord implements OwnedRecord {

	private final CommonFields commonFields = new CommonFields();

	private String identifier;

	private String taxonIdentifier;

	private DateTime dateIdentified;

	private String identificationQualifier;

	private String identificationReferences;

	private String identificationRemarks;

	private String identificationVerificationStatus;

	private String identifiedBy;

	private String typeStatus;

	@Override
	public RecordType recordType() {
		return RecordType.Identification;
	}

}
