package org.powo.model.hibernate;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

import org.gbif.dwc.terms.Term;
import org.powo.api.job.TermFactory;

@Converter
public class TermAttributeConverter implements AttributeConverter<Term, String> {

	@Override
	public String convertToDatabaseColumn(Term value) {
		return value == null ? null : value.qualifiedName();
	}

	@Override
	public Term convertToEntityAttribute(String value) {
		return value == null ? null : TermFactory.findTerm(value);
	}
}
