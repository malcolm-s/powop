package org.powo.job.dwc.pipeline;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;

import org.gbif.dwc.terms.DcTerm;
import org.gbif.dwc.terms.DwcTerm;
import org.junit.jupiter.api.Test;
import org.powo.job.dwc.description.DescriptionMapper;
import org.powo.job.dwc.exception.RequiredFieldException;
import org.powo.job.dwc.taxon.TaxonMapper;
import org.powo.model.Description;
import org.powo.model.Reference;
import org.powo.model.Taxon;
import org.powo.model.convert.StringToIsoDateTimeConverter;
import org.springframework.batch.infrastructure.item.file.transform.DefaultFieldSet;
import org.springframework.context.support.ConversionServiceFactoryBean;
import org.springframework.core.convert.ConversionService;
import org.springframework.core.convert.converter.Converter;

public class DwcaRecordMapperTest {

	private ConversionService conversionService() {
		var converters = new HashSet<Converter<?, ?>>();
		converters.add(new StringToIsoDateTimeConverter());
		var factoryBean = new ConversionServiceFactoryBean();
		factoryBean.setConverters(converters);
		factoryBean.afterPropertiesSet();
		return factoryBean.getObject();
	}

	private DwcaRecordMapper<Description> descriptionMapper(ConversionService conversionService,
			String[] fieldNames, Map<String, String> defaults) {
		return new DwcaRecordMapper<>(new DescriptionMapper(conversionService), conversionService,
				fieldNames, defaults);
	}

	@Test
	public void testMapFieldSetAppliesDefaultsAndInlineDefault() throws Exception {
		var conversionService = conversionService();
		var defaults = new HashMap<String, String>();
		defaults.put(DcTerm.identifier.qualifiedName(), "default-id");
		defaults.put(DcTerm.creator.qualifiedName(), "Default creator");
		var names = new String[] {
				DcTerm.identifier.qualifiedName(),
				DcTerm.source.qualifiedName() + " default-source",
				DcTerm.description.qualifiedName() };
		var mapper = descriptionMapper(conversionService, names, defaults);
		var description = mapper.mapFieldSet(new DefaultFieldSet(
				new String[] { "desc:1", "", "Some text" }, names));
		assertEquals("desc:1", description.getIdentifier());
		assertEquals("Default creator", description.getCreator());
		assertEquals("default-source", description.getSource());
		assertEquals("Some text", description.getDescription());
	}

	@Test
	public void testMapFieldSetUsesInlineDefaultWhenValueMissing() throws Exception {
		var conversionService = conversionService();
		var names = new String[] { DcTerm.identifier.qualifiedName() + " fallback" };
		var mapper = descriptionMapper(conversionService, names, new HashMap<>());
		var description = mapper.mapFieldSet(new DefaultFieldSet(new String[] { "" }, names));
		assertEquals("fallback", description.getIdentifier());
	}

	@Test
	public void testMapsCommonDcFields() throws Exception {
		var conversionService = conversionService();
		var mapper = descriptionMapper(conversionService, new String[0], new HashMap<>());
		var description = new Description();
		mapper.mapField(description, DcTerm.accessRights.qualifiedName(), "access");
		mapper.mapField(description, DcTerm.created.qualifiedName(), "2000-01-01T00:00:00Z");
		mapper.mapField(description, DcTerm.license.qualifiedName(), "license");
		mapper.mapField(description, DcTerm.modified.qualifiedName(), "2001-01-01T00:00:00Z");
		mapper.mapField(description, DcTerm.rights.qualifiedName(), "rights");
		mapper.mapField(description, DcTerm.rightsHolder.qualifiedName(), "holder");
		assertEquals("access", description.getAccessRights());
		assertNotNull(description.getCreated());
		assertEquals(2000, description.getCreated().getYear());
		assertEquals("license", description.getLicense());
		assertNotNull(description.getModified());
		assertEquals(2001, description.getModified().getYear());
		assertEquals("rights", description.getRights());
		assertEquals("holder", description.getRightsHolder());
	}

	@Test
	public void testOwnedRecordRequiresTaxonIdentifier() throws Exception {
		var mapper = descriptionMapper(conversionService(), new String[0], new HashMap<>());
		assertThrows(RequiredFieldException.class,
				() -> mapper.mapField(new Description(), DwcTerm.taxonID.qualifiedName(), null));
		assertThrows(RequiredFieldException.class,
				() -> mapper.mapField(new Description(), DwcTerm.taxonID.qualifiedName(), ""));
		var description = new Description();
		mapper.mapField(description, DwcTerm.taxonID.qualifiedName(), "taxon:1");
		assertNotNull(description.getTaxon());
		assertEquals("taxon:1", description.getTaxon().getIdentifier());
	}

	@Test
	public void testNonOwnedRecordRequiresAndAddsTaxonIdentifier() throws Exception {
		var conversionService = conversionService();
		var mapper = new DwcaRecordMapper<>(new org.powo.job.dwc.reference.ReferenceMapper(conversionService),
				conversionService, new String[0], new HashMap<>());
		assertThrows(RequiredFieldException.class,
				() -> mapper.mapField(new Reference(), DwcTerm.taxonID.qualifiedName(), ""));
		var reference = new Reference();
		mapper.mapField(reference, DwcTerm.taxonID.qualifiedName(), "taxon:1");
		assertEquals(1, reference.getTaxa().size());
		assertEquals("taxon:1", reference.getTaxa().iterator().next().getIdentifier());
	}

	@Test
	public void testTaxonMapsItsOwnIdentifier() throws Exception {
		var mapper = new DwcaRecordMapper<>(new TaxonMapper(conversionService()), conversionService(),
				new String[0], new HashMap<>());
		var taxon = new Taxon();
		mapper.mapField(taxon, DwcTerm.taxonID.qualifiedName(), "taxon:1");
		assertEquals("taxon:1", taxon.getIdentifier());
	}

}
