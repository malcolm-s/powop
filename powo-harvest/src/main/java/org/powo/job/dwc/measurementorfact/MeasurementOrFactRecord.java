package org.powo.job.dwc.measurementorfact;

import org.gbif.dwc.terms.Term;
import org.joda.time.DateTime;
import org.powo.job.dwc.pipeline.CommonFields;
import org.powo.job.dwc.pipeline.OwnedRecord;
import org.powo.model.constants.MeasurementUnit;
import org.powo.model.constants.RecordType;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public final class MeasurementOrFactRecord implements OwnedRecord {

	private final CommonFields commonFields = new CommonFields();

	private String identifier;

	private String taxonIdentifier;

	private String measurementAccuracy;

	private String measurementDeterminedBy;

	private DateTime measurementDeterminedDate;

	private String measurementMethod;

	private String measurementRemarks;

	private Term measurementType;

	private MeasurementUnit measurementUnit;

	private String measurementValue;

	private String bibliographicCitation;

	private String source;

	@Override
	public RecordType recordType() {
		return RecordType.MeasurementOrFact;
	}

}
