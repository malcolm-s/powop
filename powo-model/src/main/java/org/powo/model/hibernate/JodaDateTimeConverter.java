package org.powo.model.hibernate;

import java.sql.Timestamp;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

import org.joda.time.DateTime;

@Converter
public class JodaDateTimeConverter implements AttributeConverter<DateTime, Timestamp> {

	@Override
	public Timestamp convertToDatabaseColumn(DateTime value) {
		return value == null ? null : new Timestamp(value.getMillis());
	}

	@Override
	public DateTime convertToEntityAttribute(Timestamp value) {
		return value == null ? null : new DateTime(value.getTime());
	}
}
