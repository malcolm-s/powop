package org.powo.job.dwc.image;

import static org.easymock.EasyMock.createMock;
import static org.easymock.EasyMock.expect;
import static org.easymock.EasyMock.replay;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.lang.reflect.InvocationTargetException;
import java.util.SortedSet;

import org.apache.commons.beanutils.PropertyUtils;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.powo.job.dwc.TestCase;
import org.powo.job.dwc.exception.DarwinCoreProcessingException;
import org.powo.job.dwc.pipeline.DwcaRecordMapper;
import org.powo.model.constants.DescriptionType;
import org.powo.model.constants.MediaFormat;
import org.powo.model.constants.MediaType;
import org.springframework.core.convert.ConversionService;
import org.springframework.core.convert.TypeDescriptor;
import org.springframework.validation.BindException;

import com.google.common.collect.ImmutableSet;
import com.google.common.collect.ImmutableSortedSet;

public class ImageFieldSetMapperTest {

	private static final TestCase[] simpleTestCases = {
			// Standard DC terms
			new TestCase("http://purl.org/dc/terms/audience", "Audience").sets("Audience").on("audience"),
			new TestCase("http://purl.org/dc/terms/contributor", "Contributor").sets("Contributor").on("contributor"),
			new TestCase("http://purl.org/dc/terms/creator", "Creator").sets("Creator").on("creator"),
			new TestCase("http://purl.org/dc/terms/description", "Description").sets("Description").on("description"),
			new TestCase("http://purl.org/dc/terms/format", "jpg").sets(MediaFormat.jpg).on("format"),
			new TestCase("http://purl.org/dc/terms/identifier", "Identifier").sets("Identifier").on("identifier"),
			new TestCase("http://purl.org/dc/terms/publisher", "Publisher").sets("Publisher").on("publisher"),
			new TestCase("http://purl.org/dc/terms/references", "References").sets("References").on("references"),
			new TestCase("http://purl.org/dc/terms/subject", "Subject").sets("Subject").on("subject"),
			new TestCase("http://purl.org/dc/terms/title", "Title").sets("Title").on("title"),
			new TestCase("http://purl.org/dc/terms/type", "Image").sets(MediaType.Image).on("type"),

			// Audubon terms 
			new TestCase("http://rs.tdwg.org/ac/terms/caption", "Caption").sets("Caption").on("caption"),
			new TestCase("http://rs.tdwg.org/ac/terms/providerManagedID", "PMID").sets("PMID").on("providerManagedId"),
			new TestCase("http://rs.tdwg.org/ac/terms/subjectPart", "floralDiagram").sets(ImmutableSet.<DescriptionType>of(DescriptionType.floralDiagram)).on("subjectPart"),
			// Audubon term accessURI: parsing and fixing invalid URLs
			new TestCase("http://rs.tdwg.org/ac/terms/accessURI", "http://example.com/image/inga%20alba.jpg").sets("http://example.com/image/inga%20alba.jpg").on("accessUri"),
			new TestCase("http://rs.tdwg.org/ac/terms/accessURI", "http://example.com/image/inga alba.jpg").sets("http://example.com/image/inga%20alba.jpg").on("accessUri"),
			new TestCase("http://rs.tdwg.org/ac/terms/accessURI", "example.com/image/inga alba.jpg").sets("http://example.com/image/inga%20alba.jpg").on("accessUri"),

			// Adobe XMP terms
			new TestCase("http://ns.adobe.com/xap/1.0/Rating", "1.0").sets(1.0).on("rating"),
			new TestCase("http://ns.adobe.com/xap/1.0/rights/Owner", "Owner").sets("Owner").on("owner"),
	};

	@BeforeEach
	public void mockDependencies() {
		expect(conversionService.convert("jpg", MediaFormat.class)).andReturn(MediaFormat.jpg);
		expect(conversionService.convert("Image", MediaType.class)).andReturn(MediaType.Image);
		expect(conversionService.convert("floralDiagram",
				TypeDescriptor.valueOf(String.class),
				TypeDescriptor.collection(SortedSet.class, TypeDescriptor.valueOf(DescriptionType.class))))
		.andReturn(ImmutableSortedSet.<DescriptionType>of(DescriptionType.floralDiagram));
		expect(conversionService.convert("1.0", Double.class)).andReturn(new Double(1));

		replay(conversionService);
	}

	private final ImageRecord image = new ImageRecord();

	private final ConversionService conversionService = createMock(ConversionService.class);

	private final DwcaRecordMapper<ImageRecord> mapper = new DwcaRecordMapper<>(new ImageMapper(conversionService), conversionService, new String[0], new java.util.HashMap<>());

	@Test
	public void testSimpleFieldMappings() throws BindException, IllegalAccessException, InvocationTargetException, NoSuchMethodException {
		for(var test : simpleTestCases) {
			mapper.mapField(image, test.fieldName, test.value);
			assertEquals(test.expected, PropertyUtils.getSimpleProperty(image, test.propertyName));
		}
	}

	@Test
	public void testThrowsExceptionWhenTaxonIdentifierNull() throws Exception {
		var record = new ImageRecord();

		assertThrows(DarwinCoreProcessingException.class,
				() -> mapper.mapField(record, "http://rs.tdwg.org/dwc/terms/taxonID", null));
	}

	@Test
	public void testThrowsExceptionWhenTaxonIdentifierEmpty() throws Exception {
		var record = new ImageRecord();

		assertThrows(DarwinCoreProcessingException.class,
				() -> mapper.mapField(record, "http://rs.tdwg.org/dwc/terms/taxonID", ""));
	}

	@Test
	public void testAddsTaxonIdentifier() throws Exception {
		var record = new ImageRecord();

		mapper.mapField(record, "http://rs.tdwg.org/dwc/terms/taxonID", "urn:lsid:ipni.org:names:30000475-2");

		assertEquals(1, record.getTaxonIdentifiers().size());
		assertEquals("urn:lsid:ipni.org:names:30000475-2", record.getTaxonIdentifiers().iterator().next());
	}
}
