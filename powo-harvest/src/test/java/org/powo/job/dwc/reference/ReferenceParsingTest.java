/*
 * This is eMonocot, a global online biodiversity information resource.
 *
 * Copyright © 2011–2015 The Board of Trustees of the Royal Botanic Gardens, Kew and The University of Oxford
 *
 * eMonocot is free software: you can redistribute it and/or modify it under the terms of the
 * GNU Affero General Public License as published by the Free Software Foundation, either version 3
 * of the License, or (at your option) any later version.
 *
 * eMonocot is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even
 * the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Affero General Public License for more details.
 *
 * The complete text of the GNU Affero General Public License is in the source repository as the file
 * ‘COPYING’.  It is also available from <http://www.gnu.org/licenses/>.
 */
package org.powo.job.dwc.reference;

import java.util.HashMap;
import java.util.HashSet;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.powo.job.dwc.reference.FieldSetMapper;
import org.powo.model.Reference;
import org.powo.model.convert.ReferenceTypeConverter;
import org.powo.model.convert.StringToIsoDateTimeConverter;
import org.springframework.batch.infrastructure.item.ExecutionContext;
import org.springframework.batch.infrastructure.item.file.FlatFileItemReader;
import org.springframework.batch.infrastructure.item.file.mapping.DefaultLineMapper;
import org.springframework.batch.infrastructure.item.file.transform.DelimitedLineTokenizer;
import org.springframework.context.support.ConversionServiceFactoryBean;
import org.springframework.core.convert.converter.Converter;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;

public class ReferenceParsingTest {

	private Resource content = new ClassPathResource("/__files/dwc/reference.txt");

	private FlatFileItemReader<Reference> flatFileItemReader;

	@BeforeEach
	public final void setUp() throws Exception {

		var names = new String[] {
				"http://rs.tdwg.org/dwc/terms/taxonID",
				"http://purl.org/dc/terms/modified",
				"http://purl.org/dc/terms/created",
				"http://purl.org/dc/terms/identifier",
				"http://purl.org/dc/terms/bibliographicCitation",
				"http://purl.org/dc/terms/type",
				"http://purl.org/dc/terms/title",
				"http://purl.org/dc/terms/description",
				"http://purl.org/dc/terms/date",
				"http://purl.org/dc/terms/creator",
		};

		var tokenizer = new DelimitedLineTokenizer();
		tokenizer.setDelimiter(DelimitedLineTokenizer.DELIMITER_TAB);
		tokenizer.setNames(names);
		var converters = new HashSet<Converter<?, ?>>();
		converters.add(new ReferenceTypeConverter());
		converters.add(new StringToIsoDateTimeConverter());

		var factoryBean = new ConversionServiceFactoryBean();
		factoryBean.setConverters(converters);
		factoryBean.afterPropertiesSet();
		var conversionService = factoryBean.getObject();

		var fieldSetMapper = new FieldSetMapper(conversionService);
		fieldSetMapper.setFieldNames(names);
		fieldSetMapper.setDefaultValues(new HashMap<>());
		var lineMapper = new DefaultLineMapper<Reference>();
		lineMapper.setFieldSetMapper(fieldSetMapper);
		lineMapper.setLineTokenizer(tokenizer);

		flatFileItemReader = new FlatFileItemReader<>(lineMapper);
		flatFileItemReader.setEncoding("UTF-8");
		flatFileItemReader.setLinesToSkip(0);
		flatFileItemReader.setResource(content);
	}

	/**
	 * @throws Exception if there is a problem accessing the file
	 */
	@Test
	public final void testRead() throws Exception {
		flatFileItemReader.open(new ExecutionContext());
		flatFileItemReader.read();
	}
}
