package org.powo.job.dwc.image;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.easymock.EasyMock.*;

import java.lang.reflect.InvocationTargetException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Locale;
import java.util.SortedSet;
import java.util.TreeSet;

import org.apache.commons.beanutils.PropertyUtils;
import org.junit.jupiter.api.Test;
import org.powo.job.dwc.TestCase;
import org.powo.job.dwc.description.DescriptionMapper;
import org.powo.job.dwc.pipeline.DwcaRecordMapper;
import org.powo.job.dwc.exception.RequiredFieldException;
import org.powo.model.Description;
import org.powo.model.Reference;
import org.powo.model.constants.DescriptionType;
import org.springframework.core.convert.ConversionService;
import org.springframework.core.convert.TypeDescriptor;
import org.springframework.validation.BindException;

public class DescriptionFieldSetMapperTest {

	private static final TestCase[] simpleTestCases = {
			new TestCase("http://purl.org/dc/terms/audience", "Audience").sets("Audience").on("audience"),
			new TestCase("http://purl.org/dc/terms/creator", "Creator").sets("Creator").on("creator"),
			new TestCase("http://purl.org/dc/terms/contributor", "Contributor").sets("Contributor").on("contributor"),
			new TestCase("http://purl.org/dc/terms/description", "Description").sets("Description").on("description"),
			new TestCase("http://purl.org/dc/terms/identifier", "Identifier").sets("Identifier").on("identifier"),
			new TestCase("http://purl.org/dc/terms/language", "en").sets(Locale.ENGLISH).on("language"),
			new TestCase("http://purl.org/dc/terms/source", "Source").sets("Source").on("source"),
	};

	private final Description description = new Description();

	private final ConversionService conversionService = createMock(ConversionService.class);

	private final DwcaRecordMapper<Description> mapper = new DwcaRecordMapper<>(new DescriptionMapper(conversionService), conversionService, new String[0], new java.util.HashMap<>());

	public void mockDependencies() {
		expect(conversionService.convert("en", Locale.class)).andReturn(Locale.ENGLISH);

		replay(conversionService);
	}

	@Test
	public void testSimpleFieldMappings() throws BindException, IllegalAccessException, InvocationTargetException, NoSuchMethodException {
		mockDependencies();
		for(var test : simpleTestCases) {
			mapper.mapField(description, test.fieldName, test.value);
			assertEquals(test.expected, PropertyUtils.getSimpleProperty(description, test.propertyName));
		}
	}

	@Test
	public void testMultiTypeMapping() throws BindException {
		var inputString = "morphology:reproductive:fruits|sex:male";
		var expected = new TreeSet<DescriptionType>(Arrays.asList(DescriptionType.morphologyReproductiveFruit, DescriptionType.sexMale));
		expect(conversionService.convert(inputString,
				TypeDescriptor.valueOf(String.class),
				TypeDescriptor.collection(SortedSet.class, TypeDescriptor.valueOf(DescriptionType.class))))
		.andReturn(expected);
		replay(conversionService);

		mapper.mapField(description, "http://purl.org/dc/terms/type", inputString);
		assertEquals(description.getTypes(), expected);
	}

	@Test
	public void testMultiReferenceFieldMapping() throws BindException {
		mapper.mapField(description, "http://purl.org/dc/terms/references", "Reference 1,Reference 2");
		assertEquals(description.getReferences().size(), 2);

		var ids = new ArrayList<String>();
		for(var reference : description.getReferences()) {
			ids.add(reference.getIdentifier());
		}
		assertEquals(ids, Arrays.asList("Reference 1", "Reference 2"));
	}

	@Test
	public void testThrowsExceptionWhenTaxonIdentifierNull() throws Exception {
		var description = new Description();

		assertThrows(RequiredFieldException.class,
				() -> mapper.mapField(description, "http://rs.tdwg.org/dwc/terms/taxonID", null));
	}

	@Test
	public void testThrowsExceptionWhenTaxonIdentifierEmpty() throws Exception {
		var description = new Description();

		assertThrows(RequiredFieldException.class,
				() -> mapper.mapField(description, "http://rs.tdwg.org/dwc/terms/taxonID", ""));
	}

	@Test
	public void testAddsTemporaryTaxonWithIdentifier() throws Exception {				
		var description = new Description();
		
		mapper.mapField(description, "http://rs.tdwg.org/dwc/terms/taxonID", "urn:lsid:ipni.org:names:30000475-2");

		assertNotNull(description.getTaxon());
		assertEquals("urn:lsid:ipni.org:names:30000475-2", description.getTaxon().getIdentifier());
	}
}
