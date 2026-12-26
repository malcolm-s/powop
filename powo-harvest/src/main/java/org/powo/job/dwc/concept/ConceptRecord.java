package org.powo.job.dwc.concept;

import java.util.ArrayList;
import java.util.List;

import org.powo.job.dwc.pipeline.CommonFields;
import org.powo.job.dwc.pipeline.NonOwnedRecord;
import org.powo.model.constants.RecordType;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public final class ConceptRecord implements NonOwnedRecord {

	private final CommonFields commonFields = new CommonFields();

	private final List<String> taxonIdentifiers = new ArrayList<>();

	private String identifier;

	private String creator;

	private String altLabel;

	private String prefLabel;

	private String definition;

	private String sourceIdentifier;

	private String prefSymbolIdentifier;

	@Override
	public RecordType recordType() {
		return RecordType.Concept;
	}

}
