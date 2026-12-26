package org.powo.job.dwc.identifier;

import org.gbif.dwc.terms.DcTerm;
import org.powo.api.job.TermFactory;
import org.powo.job.dwc.pipeline.RecordMapping;
import org.springframework.validation.BindException;

public class IdentifierMapper implements RecordMapping<IdentifierRecord> {

	public IdentifierMapper() {
	}

	@Override
	public IdentifierRecord newRecord() {
		return new IdentifierRecord();
	}

	@Override
	public void mapField(final IdentifierRecord object, final String fieldName, final String value)
			throws BindException {
		var term = TermFactory.findTerm(fieldName);
		if (term instanceof DcTerm dcTerm) {
			switch (dcTerm) {
			case format:
				object.setFormat(value);
				break;
			case identifier:
				object.setIdentifier(value);
				break;
			case subject:
				object.setSubject(value);
				break;
			case title:
				object.setTitle(value);
				break;
			default:
				break;
			}
		}
	}

}
