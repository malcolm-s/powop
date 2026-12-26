package org.powo.job.dwc.typeandspecimen;

import java.util.ArrayList;
import java.util.List;

import org.gbif.ecat.voc.Rank;
import org.gbif.ecat.voc.Sex;
import org.gbif.ecat.voc.TypeStatus;
import org.powo.job.dwc.pipeline.CommonFields;
import org.powo.job.dwc.pipeline.NonOwnedRecord;
import org.powo.model.constants.RecordType;
import org.powo.model.constants.TypeDesignationType;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public final class TypeAndSpecimenRecord implements NonOwnedRecord {

	private final CommonFields commonFields = new CommonFields();

	private final List<String> taxonIdentifiers = new ArrayList<>();

	private String identifier;

	private String bibliographicCitation;

	private String catalogNumber;

	private String collectionCode;

	private Double decimalLatitude;

	private Double decimalLongitude;

	private String institutionCode;

	private String locality;

	private String recordedBy;

	private String scientificName;

	private Sex sex;

	private String source;

	private Rank taxonRank;

	private String typeDesignatedBy;

	private TypeDesignationType typeDesignationType;

	private TypeStatus typeStatus;

	private String verbatimEventDate;

	private String verbatimLabel;

	private String verbatimLatitude;

	private String verbatimLongitude;

	@Override
	public RecordType recordType() {
		return RecordType.TypeAndSpecimen;
	}

}
