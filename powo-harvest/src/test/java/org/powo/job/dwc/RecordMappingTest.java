package org.powo.job.dwc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;

import org.gbif.dwc.terms.DcTerm;
import org.gbif.dwc.terms.DwcTerm;
import org.gbif.dwc.terms.GbifTerm;
import org.gbif.dwc.terms.IucnTerm;
import org.gbif.ecat.voc.Rank;
import org.gbif.ecat.voc.TypeStatus;
import org.junit.jupiter.api.Test;
import org.powo.api.job.SkosTerm;
import org.powo.harvest.config.HarvestConversionConfiguration;
import org.powo.job.dwc.concept.ConceptMapper;
import org.powo.job.dwc.concept.ConceptRecord;
import org.powo.job.dwc.distribution.DistributionMapper;
import org.powo.job.dwc.distribution.DistributionRecord;
import org.powo.job.dwc.identifier.IdentifierMapper;
import org.powo.job.dwc.identifier.IdentifierRecord;
import org.powo.job.dwc.identification.IdentificationMapper;
import org.powo.job.dwc.identification.IdentificationRecord;
import org.powo.job.dwc.measurementorfact.MeasurementOrFactMapper;
import org.powo.job.dwc.measurementorfact.MeasurementOrFactRecord;
import org.powo.job.dwc.pipeline.DwcaRecordMapper;
import org.powo.job.dwc.typeandspecimen.TypeAndSpecimenMapper;
import org.powo.job.dwc.typeandspecimen.TypeAndSpecimenRecord;
import org.powo.job.dwc.vernacularname.VernacularNameMapper;
import org.powo.job.dwc.vernacularname.VernacularNameRecord;
import org.springframework.core.convert.ConversionService;

public class RecordMappingTest {

	private ConversionService conversionService() throws Exception {
		var factoryBean = new HarvestConversionConfiguration().conversionService();
		factoryBean.afterPropertiesSet();
		return factoryBean.getObject();
	}

	private <T extends org.powo.job.dwc.pipeline.DarwinCoreRecord> DwcaRecordMapper<T> mapper(
			org.powo.job.dwc.pipeline.RecordMapping<T> mapping) throws Exception {
		var conversionService = conversionService();
		return new DwcaRecordMapper<>(mapping, conversionService, new String[0], new HashMap<>());
	}

	@Test
	public void testDistributionMapper() throws Exception {
		var mapper = mapper(new DistributionMapper(conversionService()));
		var record = new DistributionRecord();
		mapper.mapField(record, DwcTerm.taxonID.qualifiedName(), "taxon:1");
		mapper.mapField(record, DcTerm.identifier.qualifiedName(), "dist:1");
		mapper.mapField(record, DwcTerm.locationID.qualifiedName(), "TDWG:COS");
		mapper.mapField(record, DwcTerm.locality.qualifiedName(), "Costa Rica");
		mapper.mapField(record, DwcTerm.establishmentMeans.qualifiedName(), "native");
		mapper.mapField(record, DwcTerm.occurrenceStatus.qualifiedName(), "present");
		mapper.mapField(record, DwcTerm.occurrenceRemarks.qualifiedName(), "A remark");
		mapper.mapField(record, IucnTerm.threatStatus.qualifiedName(), "Least_Concern");
		mapper.mapField(record, DcTerm.source.qualifiedName(), "ref:1,ref:2");
		assertEquals("taxon:1", record.getTaxonIdentifier());
		assertEquals("dist:1", record.getIdentifier());
		assertNotNull(record.getLocation());
		assertEquals("Costa Rica", record.getLocality());
		assertNotNull(record.getEstablishmentMeans());
		assertNotNull(record.getOccurrenceStatus());
		assertEquals("A remark", record.getOccurrenceRemarks());
		assertNotNull(record.getThreatStatus());
		assertEquals(2, record.getReferenceIdentifiers().size());
	}

	@Test
	public void testConceptMapper() throws Exception {
		var mapper = mapper(new ConceptMapper());
		var record = new ConceptRecord();
		mapper.mapField(record, DwcTerm.taxonID.qualifiedName(), "taxon:1");
		mapper.mapField(record, DcTerm.identifier.qualifiedName(), "concept:1");
		mapper.mapField(record, DcTerm.creator.qualifiedName(), "Creator");
		mapper.mapField(record, DcTerm.source.qualifiedName(), "ref:1");
		mapper.mapField(record, SkosTerm.altLabel.qualifiedName(), "Alt");
		mapper.mapField(record, SkosTerm.prefLabel.qualifiedName(), "Pref");
		mapper.mapField(record, SkosTerm.definition.qualifiedName(), "Definition");
		mapper.mapField(record, SkosTerm.prefSymbol.qualifiedName(), "img:1");
		assertEquals("taxon:1", record.getTaxonIdentifiers().iterator().next());
		assertEquals("concept:1", record.getIdentifier());
		assertEquals("Creator", record.getCreator());
		assertEquals("ref:1", record.getSourceIdentifier());
		assertEquals("Alt", record.getAltLabel());
		assertEquals("Pref", record.getPrefLabel());
		assertEquals("Definition", record.getDefinition());
		assertEquals("img:1", record.getPrefSymbolIdentifier());
	}

	@Test
	public void testIdentifierMapper() throws Exception {
		var mapper = mapper(new IdentifierMapper());
		var record = new IdentifierRecord();
		mapper.mapField(record, DwcTerm.taxonID.qualifiedName(), "taxon:1");
		mapper.mapField(record, DcTerm.identifier.qualifiedName(), "identifier:1");
		mapper.mapField(record, DcTerm.format.qualifiedName(), "text/html");
		mapper.mapField(record, DcTerm.subject.qualifiedName(), "Subject");
		mapper.mapField(record, DcTerm.title.qualifiedName(), "Title");
		assertEquals("taxon:1", record.getTaxonIdentifier());
		assertEquals("identifier:1", record.getIdentifier());
		assertEquals("text/html", record.getFormat());
		assertEquals("Subject", record.getSubject());
		assertEquals("Title", record.getTitle());
	}

	@Test
	public void testIdentificationMapper() throws Exception {
		var mapper = mapper(new IdentificationMapper(conversionService()));
		var record = new IdentificationRecord();
		mapper.mapField(record, DwcTerm.taxonID.qualifiedName(), "taxon:1");
		mapper.mapField(record, DwcTerm.identificationID.qualifiedName(), "identification:1");
		mapper.mapField(record, DwcTerm.identifiedBy.qualifiedName(), "Determiner");
		mapper.mapField(record, DwcTerm.dateIdentified.qualifiedName(), "2000-01-01T00:00:00Z");
		mapper.mapField(record, DwcTerm.identificationQualifier.qualifiedName(), "cf.");
		mapper.mapField(record, DwcTerm.identificationReferences.qualifiedName(), "References");
		mapper.mapField(record, DwcTerm.identificationRemarks.qualifiedName(), "Remarks");
		mapper.mapField(record, DwcTerm.identificationVerificationStatus.qualifiedName(), "Verified");
		mapper.mapField(record, DwcTerm.typeStatus.qualifiedName(), "Holotype");
		assertEquals("taxon:1", record.getTaxonIdentifier());
		assertEquals("identification:1", record.getIdentifier());
		assertEquals("Determiner", record.getIdentifiedBy());
		assertEquals(2000, record.getDateIdentified().getYear());
		assertEquals("cf.", record.getIdentificationQualifier());
		assertEquals("References", record.getIdentificationReferences());
		assertEquals("Remarks", record.getIdentificationRemarks());
		assertEquals("Verified", record.getIdentificationVerificationStatus());
		assertEquals("Holotype", record.getTypeStatus());
	}

	@Test
	public void testMeasurementOrFactMapper() throws Exception {
		var mapper = mapper(new MeasurementOrFactMapper(conversionService()));
		var record = new MeasurementOrFactRecord();
		mapper.mapField(record, DwcTerm.taxonID.qualifiedName(), "taxon:1");
		mapper.mapField(record, DwcTerm.measurementID.qualifiedName(), "measurement:1");
		mapper.mapField(record, DwcTerm.measurementType.qualifiedName(),
				"http://purl.org/dc/terms/format");
		mapper.mapField(record, DwcTerm.measurementValue.qualifiedName(), "12");
		mapper.mapField(record, DwcTerm.measurementAccuracy.qualifiedName(), "0.5");
		mapper.mapField(record, DwcTerm.measurementDeterminedBy.qualifiedName(), "Determiner");
		mapper.mapField(record, DwcTerm.measurementDeterminedDate.qualifiedName(), "2000-01-01T00:00:00Z");
		mapper.mapField(record, DwcTerm.measurementMethod.qualifiedName(), "Method");
		mapper.mapField(record, DwcTerm.measurementRemarks.qualifiedName(), "Remarks");
		mapper.mapField(record, DcTerm.bibliographicCitation.qualifiedName(), "Citation");
		mapper.mapField(record, DcTerm.source.qualifiedName(), "Source");
		assertEquals("taxon:1", record.getTaxonIdentifier());
		assertEquals("measurement:1", record.getIdentifier());
		assertNotNull(record.getMeasurementType());
		assertEquals("12", record.getMeasurementValue());
		assertEquals("0.5", record.getMeasurementAccuracy());
		assertEquals("Determiner", record.getMeasurementDeterminedBy());
		assertEquals(2000, record.getMeasurementDeterminedDate().getYear());
		assertEquals("Method", record.getMeasurementMethod());
		assertEquals("Remarks", record.getMeasurementRemarks());
		assertEquals("Citation", record.getBibliographicCitation());
		assertEquals("Source", record.getSource());
	}

	@Test
	public void testVernacularNameMapper() throws Exception {
		var mapper = mapper(new VernacularNameMapper(conversionService()));
		var record = new VernacularNameRecord();
		mapper.mapField(record, DwcTerm.taxonID.qualifiedName(), "taxon:1");
		mapper.mapField(record, DcTerm.identifier.qualifiedName(), "name:1");
		mapper.mapField(record, DcTerm.language.qualifiedName(), "en");
		mapper.mapField(record, DcTerm.source.qualifiedName(), "Source");
		mapper.mapField(record, DcTerm.temporal.qualifiedName(), "Summer");
		mapper.mapField(record, DwcTerm.countryCode.qualifiedName(), "GB");
		mapper.mapField(record, DwcTerm.locality.qualifiedName(), "Locality");
		mapper.mapField(record, DwcTerm.locationID.qualifiedName(), "TDWG:COS");
		mapper.mapField(record, DwcTerm.taxonRemarks.qualifiedName(), "Remarks");
		mapper.mapField(record, DwcTerm.vernacularName.qualifiedName(), "Common name");
		mapper.mapField(record, GbifTerm.organismPart.qualifiedName(), "Leaf");
		mapper.mapField(record, GbifTerm.isPlural.qualifiedName(), "true");
		mapper.mapField(record, GbifTerm.isPreferredName.qualifiedName(), "false");
		assertEquals("taxon:1", record.getTaxonIdentifier());
		assertEquals("name:1", record.getIdentifier());
		assertEquals("en", record.getLanguage().getLanguage());
		assertEquals("Source", record.getSource());
		assertEquals("Summer", record.getTemporal());
		assertEquals("GB", record.getCountryCode());
		assertEquals("Locality", record.getLocality());
		assertNotNull(record.getLocation());
		assertEquals("Remarks", record.getTaxonRemarks());
		assertEquals("Common name", record.getVernacularName());
		assertEquals("Leaf", record.getOrganismPart());
		assertTrue(record.getPlural());
		assertEquals(false, record.getPreferredName());
	}

	@Test
	public void testTypeAndSpecimenMapper() throws Exception {
		var mapper = mapper(new TypeAndSpecimenMapper(conversionService()));
		var record = new TypeAndSpecimenRecord();
		mapper.mapField(record, DwcTerm.taxonID.qualifiedName(), "taxon:1");
		mapper.mapField(record, DwcTerm.occurrenceID.qualifiedName(), "type:1");
		mapper.mapField(record, DcTerm.bibliographicCitation.qualifiedName(), "Citation");
		mapper.mapField(record, DcTerm.source.qualifiedName(), "Source");
		mapper.mapField(record, DwcTerm.catalogNumber.qualifiedName(), "cat:1");
		mapper.mapField(record, DwcTerm.collectionCode.qualifiedName(), "Collection");
		mapper.mapField(record, DwcTerm.institutionCode.qualifiedName(), "Institution");
		mapper.mapField(record, DwcTerm.locality.qualifiedName(), "Locality");
		mapper.mapField(record, DwcTerm.recordedBy.qualifiedName(), "Collector");
		mapper.mapField(record, DwcTerm.scientificName.qualifiedName(), "Scientific name");
		mapper.mapField(record, DwcTerm.decimalLatitude.qualifiedName(), "10.5");
		mapper.mapField(record, DwcTerm.decimalLongitude.qualifiedName(), "20.5");
		mapper.mapField(record, DwcTerm.taxonRank.qualifiedName(), "species");
		mapper.mapField(record, DwcTerm.typeStatus.qualifiedName(), "holotype");
		mapper.mapField(record, DwcTerm.verbatimEventDate.qualifiedName(), "Event date");
		mapper.mapField(record, DwcTerm.verbatimLatitude.qualifiedName(), "North");
		mapper.mapField(record, DwcTerm.verbatimLongitude.qualifiedName(), "West");
		mapper.mapField(record, GbifTerm.typeDesignatedBy.qualifiedName(), "Designated by");
		mapper.mapField(record, GbifTerm.verbatimLabel.qualifiedName(), "Label");
		assertEquals("taxon:1", record.getTaxonIdentifiers().iterator().next());
		assertEquals("type:1", record.getIdentifier());
		assertEquals("Citation", record.getBibliographicCitation());
		assertEquals("Source", record.getSource());
		assertEquals("cat:1", record.getCatalogNumber());
		assertEquals("Collection", record.getCollectionCode());
		assertEquals("Institution", record.getInstitutionCode());
		assertEquals("Locality", record.getLocality());
		assertEquals("Collector", record.getRecordedBy());
		assertEquals("Scientific name", record.getScientificName());
		assertEquals(10.5, record.getDecimalLatitude());
		assertEquals(20.5, record.getDecimalLongitude());
		assertEquals(Rank.SPECIES, record.getTaxonRank());
		assertEquals(TypeStatus.holotype, record.getTypeStatus());
		assertEquals("Event date", record.getVerbatimEventDate());
		assertEquals("North", record.getVerbatimLatitude());
		assertEquals("West", record.getVerbatimLongitude());
		assertEquals("Designated by", record.getTypeDesignatedBy());
		assertEquals("Label", record.getVerbatimLabel());
	}

}
