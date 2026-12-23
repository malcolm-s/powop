package org.powo.model.convert;

import java.util.SortedSet;
import java.util.TreeSet;

import org.powo.model.constants.DescriptionType;
import org.springframework.core.convert.converter.Converter;

public class DescriptionTypeSetConverter implements Converter<String, SortedSet<DescriptionType>> {
	@Override
	public SortedSet<DescriptionType> convert(String source) {
		source = source.trim();
		var result = new TreeSet<DescriptionType>();
		if(source != null && !source.isEmpty()) {
			for(var type : source.split("\\|")) {
				result.add(DescriptionType.fromString(type.trim()));
			}
		}

		return result;
	}
}
