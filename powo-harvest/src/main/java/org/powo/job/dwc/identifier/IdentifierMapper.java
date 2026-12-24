package org.powo.job.dwc.identifier;

import org.gbif.dwc.terms.DcTerm;
import org.powo.api.job.TermFactory;
import org.powo.job.dwc.pipeline.RecordMapping;
import org.powo.model.Identifier;
import org.springframework.validation.BindException;

public class IdentifierMapper implements RecordMapping<Identifier> {

	public IdentifierMapper() {
	}

	@Override
	public Identifier newRecord() {
		return new Identifier();
	}

	@Override
	public void mapField(final Identifier object, final String fieldName, final String value) throws BindException {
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
