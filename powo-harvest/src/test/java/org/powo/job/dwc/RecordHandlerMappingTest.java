package org.powo.job.dwc;

import static org.easymock.EasyMock.expect;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;
import java.util.TreeSet;

import org.gbif.dwc.terms.DwcTerm;
import org.joda.time.DateTime;
import org.junit.jupiter.api.Test;
import org.powo.job.dwc.concept.ConceptHandler;
import org.powo.job.dwc.concept.ConceptRecord;
import org.powo.job.dwc.description.DescriptionHandler;
import org.powo.job.dwc.description.DescriptionRecord;
import org.powo.job.dwc.distribution.DistributionHandler;
import org.powo.job.dwc.distribution.DistributionRecord;
import org.powo.job.dwc.exception.DarwinCoreProcessingException;
import org.powo.job.dwc.identifier.IdentifierHandler;
import org.powo.job.dwc.identifier.IdentifierRecord;
import org.powo.job.dwc.identification.IdentificationHandler;
import org.powo.job.dwc.identification.IdentificationRecord;
import org.powo.job.dwc.image.ImageHandler;
import org.powo.job.dwc.image.ImageRecord;
import org.powo.job.dwc.measurementorfact.MeasurementOrFactHandler;
import org.powo.job.dwc.measurementorfact.MeasurementOrFactRecord;
import org.powo.job.dwc.pipeline.ImportSessionTestFixture;
import org.powo.job.dwc.reference.ReferenceHandler;
import org.powo.job.dwc.reference.ReferenceRecord;
import org.powo.job.dwc.typeandspecimen.TypeAndSpecimenHandler;
import org.powo.job.dwc.typeandspecimen.TypeAndSpecimenRecord;
import org.powo.job.dwc.vernacularname.VernacularNameHandler;
import org.powo.job.dwc.vernacularname.VernacularNameRecord;
import org.powo.model.Taxon;
import org.powo.model.constants.DescriptionType;
import org.powo.model.constants.Location;
import org.powo.model.constants.MediaFormat;
import org.powo.model.constants.MediaType;
import org.powo.model.constants.ReferenceType;

public class RecordHandlerMappingTest {

	@Test
	public void testDescriptionHandlerCreateAndUpdate() {
		var fixture = new ImportSessionTestFixture();
		fixture.expectSource();
		expect(fixture.references.findByIdentifier("ref:1")).andReturn(Optional.empty());
		fixture.replay();
		var handler = new DescriptionHandler(fixture.session, null);
		var record = new DescriptionRecord();
		record.setIdentifier("desc:1");
		record.setAudience("Audience");
		record.setContributor("Contributor");
		record.setCreator("Creator");
		record.setDescription("Text");
		record.setLanguage(java.util.Locale.ENGLISH);
		record.setSource("Source");
		record.setTypes(new TreeSet<>(List.of(DescriptionType.use)));
		record.getReferenceIdentifiers().add("ref:1");
		var description = handler.create(record);
		assertEquals("desc:1", description.getIdentifier());
		assertEquals("Audience", description.getAudience());
		assertEquals("Contributor", description.getContributor());
		assertEquals("Creator", description.getCreator());
		assertEquals("Text", description.getDescription());
		assertEquals(java.util.Locale.ENGLISH, description.getLanguage());
		assertEquals("Source", description.getSource());
		assertEquals(1, description.getTypes().size());
		assertEquals(1, description.getReferences().size());
		assertEquals("ref:1", description.getReferences().iterator().next().getIdentifier());
		record.setDescription("Changed");
		handler.update(description, record);
		assertEquals("Changed", description.getDescription());
		fixture.verify();
	}

	@Test
	public void testDistributionHandlerCreateAndValidate() {
		var fixture = new ImportSessionTestFixture();
		fixture.expectSource().anyTimes();
		expect(fixture.references.findByIdentifier("ref:1")).andReturn(Optional.empty());
		fixture.replay();
		var handler = new DistributionHandler(fixture.session, null);
		var record = new DistributionRecord();
		record.setIdentifier("dist:1");
		record.setLocality("Costa Rica");
		record.setLocation(Location.fromString("COS"));
		record.setOccurrenceRemarks("Remark");
		record.getReferenceIdentifiers().add("ref:1");
		var distribution = handler.create(record);
		assertEquals("dist:1", distribution.getIdentifier());
		assertEquals("Costa Rica", distribution.getLocality());
		assertNotNull(distribution.getLocation());
		assertEquals("Remark", distribution.getOccurrenceRemarks());
		assertEquals(1, distribution.getReferences().size());
		record.setLocality("Changed");
		handler.update(distribution, record);
		assertEquals("Changed", distribution.getLocality());
		assertThrows(DarwinCoreProcessingException.class,
				() -> handler.validate(new DistributionRecord()));
		fixture.verify();
	}

	@Test
	public void testIdentifierHandlerCreateAndUpdate() {
		var fixture = new ImportSessionTestFixture();
		fixture.replay();
		var handler = new IdentifierHandler(null);
		var record = new IdentifierRecord();
		record.setIdentifier("identifier:1");
		record.setFormat("format");
		record.setSubject("subject");
		record.setTitle("title");
		var identifier = handler.create(record);
		assertEquals("identifier:1", identifier.getIdentifier());
		assertEquals("format", identifier.getFormat());
		assertEquals("subject", identifier.getSubject());
		assertEquals("title", identifier.getTitle());
		record.setTitle("changed");
		handler.update(identifier, record);
		assertEquals("changed", identifier.getTitle());
		handler.validate(record);
		fixture.verify();
	}

	@Test
	public void testIdentificationHandlerCreateAndUpdate() {
		var fixture = new ImportSessionTestFixture();
		fixture.replay();
		var handler = new IdentificationHandler(null);
		var record = new IdentificationRecord();
		record.setIdentifier("identification:1");
		record.setDateIdentified(new DateTime(2000));
		record.setIdentifiedBy("Determiner");
		record.setIdentificationQualifier("cf.");
		record.setIdentificationReferences("References");
		record.setIdentificationRemarks("Remarks");
		record.setIdentificationVerificationStatus("Verified");
		record.setTypeStatus("Holotype");
		var identification = handler.create(record);
		assertEquals("identification:1", identification.getIdentifier());
		assertEquals(new DateTime(2000), identification.getDateIdentified());
		assertEquals("Determiner", identification.getIdentifiedBy());
		assertEquals("cf.", identification.getIdentificationQualifier());
		assertEquals("References", identification.getIdentificationReferences());
		assertEquals("Remarks", identification.getIdentificationRemarks());
		assertEquals("Verified", identification.getIdentificationVerificationStatus());
		assertEquals("Holotype", identification.getTypeStatus());
		record.setIdentifiedBy("Changed");
		handler.update(identification, record);
		assertEquals("Changed", identification.getIdentifiedBy());
		handler.validate(record);
		fixture.verify();
	}

	@Test
	public void testMeasurementOrFactHandlerCreateAndValidate() {
		var fixture = new ImportSessionTestFixture();
		fixture.replay();
		var handler = new MeasurementOrFactHandler(fixture.session, null);
		var record = new MeasurementOrFactRecord();
		record.setIdentifier("measurement:1");
		record.setMeasurementType(DwcTerm.measurementType);
		record.setMeasurementValue("12");
		record.setMeasurementAccuracy("0.5");
		record.setMeasurementDeterminedBy("Determiner");
		record.setMeasurementDeterminedDate(new DateTime(2000));
		record.setMeasurementMethod("Method");
		record.setMeasurementRemarks("Remarks");
		record.setBibliographicCitation("Citation");
		record.setSource("Source");
		var measurement = handler.create(record);
		assertEquals("measurement:1", measurement.getIdentifier());
		assertEquals(DwcTerm.measurementType, measurement.getMeasurementType());
		assertEquals("12", measurement.getMeasurementValue());
		assertEquals("0.5", measurement.getMeasurementAccuracy());
		assertEquals("Determiner", measurement.getMeasurementDeterminedBy());
		assertEquals(new DateTime(2000), measurement.getMeasurementDeterminedDate());
		assertEquals("Method", measurement.getMeasurementMethod());
		assertEquals("Remarks", measurement.getMeasurementRemarks());
		assertEquals("Citation", measurement.getBibliographicCitation());
		assertEquals("Source", measurement.getSource());
		record.setMeasurementValue("changed");
		handler.update(measurement, record);
		assertEquals("changed", measurement.getMeasurementValue());
		assertThrows(DarwinCoreProcessingException.class,
				() -> handler.validate(new MeasurementOrFactRecord()));
		fixture.verify();
	}

	@Test
	public void testVernacularNameHandlerCreateAndValidate() {
		var fixture = new ImportSessionTestFixture();
		fixture.replay();
		var handler = new VernacularNameHandler(fixture.session, null);
		var record = new VernacularNameRecord();
		record.setIdentifier("name:1");
		record.setCountryCode("GB");
		record.setLanguage(java.util.Locale.ENGLISH);
		record.setLocality("Locality");
		record.setLocation(Location.fromString("COS"));
		record.setOrganismPart("Leaf");
		record.setPlural(true);
		record.setPreferredName(false);
		record.setSource("Source");
		record.setTaxonRemarks("Remarks");
		record.setTemporal("Summer");
		record.setVernacularName("Common name");
		var name = handler.create(record);
		assertEquals("name:1", name.getIdentifier());
		assertEquals("GB", name.getCountryCode());
		assertEquals(java.util.Locale.ENGLISH, name.getLanguage());
		assertEquals("Locality", name.getLocality());
		assertNotNull(name.getLocation());
		assertEquals("Leaf", name.getOrganismPart());
		assertTrue(name.getPlural());
		assertEquals(false, name.getPreferredName());
		assertEquals("Source", name.getSource());
		assertEquals("Remarks", name.getTaxonRemarks());
		assertEquals("Summer", name.getTemporal());
		assertEquals("Common name", name.getVernacularName());
		record.setVernacularName("Changed");
		handler.update(name, record);
		assertEquals("Changed", name.getVernacularName());
		assertThrows(DarwinCoreProcessingException.class,
				() -> handler.validate(new VernacularNameRecord()));
		fixture.verify();
	}

	@Test
	public void testReferenceHandlerCreateAndUpdate() {
		var fixture = new ImportSessionTestFixture();
		fixture.replay();
		var handler = new ReferenceHandler(null);
		var record = new ReferenceRecord();
		record.setIdentifier("ref:1");
		record.setBibliographicCitation("Citation");
		record.setCreator("Creator");
		record.setDate("2000");
		record.setDescription("Description");
		record.setLanguage(java.util.Locale.ENGLISH);
		record.setSource("Source");
		record.setSubject("Subject");
		record.setTaxonRemarks("Remarks");
		record.setTitle("Title");
		record.setType(ReferenceType.publication);
		record.setUri("http://example.com");
		var reference = handler.create(record);
		assertEquals("ref:1", reference.getIdentifier());
		assertEquals("Citation", reference.getBibliographicCitation());
		assertEquals("Creator", reference.getCreator());
		assertEquals("2000", reference.getDate());
		assertEquals("Description", reference.getDescription());
		assertEquals(java.util.Locale.ENGLISH, reference.getLanguage());
		assertEquals("Source", reference.getSource());
		assertEquals("Subject", reference.getSubject());
		assertEquals("Remarks", reference.getTaxonRemarks());
		assertEquals("Title", reference.getTitle());
		assertEquals(ReferenceType.publication, reference.getType());
		assertEquals("http://example.com", reference.getUri());
		record.setTitle("Changed");
		handler.update(reference, record);
		assertEquals("Changed", reference.getTitle());
		fixture.verify();
	}

	@Test
	public void testTypeAndSpecimenHandlerCreateAndUpdate() {
		var fixture = new ImportSessionTestFixture();
		fixture.replay();
		var handler = new TypeAndSpecimenHandler(null);
		var record = new TypeAndSpecimenRecord();
		record.setIdentifier("type:1");
		record.setBibliographicCitation("Citation");
		record.setCatalogNumber("cat:1");
		record.setCollectionCode("Collection");
		record.setDecimalLatitude(10.5);
		record.setDecimalLongitude(20.5);
		record.setInstitutionCode("Institution");
		record.setLocality("Locality");
		record.setRecordedBy("Collector");
		record.setScientificName("Scientific name");
		record.setSource("Source");
		record.setTypeDesignatedBy("Designated by");
		record.setVerbatimEventDate("Event date");
		record.setVerbatimLabel("Label");
		record.setVerbatimLatitude("North");
		record.setVerbatimLongitude("West");
		var type = handler.create(record);
		assertEquals("type:1", type.getIdentifier());
		assertEquals("Citation", type.getBibliographicCitation());
		assertEquals("cat:1", type.getCatalogNumber());
		assertEquals("Collection", type.getCollectionCode());
		assertEquals(10.5, type.getDecimalLatitude());
		assertEquals(20.5, type.getDecimalLongitude());
		assertEquals("Institution", type.getInstitutionCode());
		assertEquals("Locality", type.getLocality());
		assertEquals("Collector", type.getRecordedBy());
		assertEquals("Scientific name", type.getScientificName());
		assertEquals("Source", type.getSource());
		assertEquals("Designated by", type.getTypeDesignatedBy());
		assertEquals("Event date", type.getVerbatimEventDate());
		assertEquals("Label", type.getVerbatimLabel());
		assertEquals("North", type.getVerbatimLatitude());
		assertEquals("West", type.getVerbatimLongitude());
		record.setCatalogNumber("cat:2");
		handler.update(type, record);
		assertEquals("cat:2", type.getCatalogNumber());
		fixture.verify();
	}

	@Test
	public void testConceptHandlerResolvesSourceAndPrefSymbol() {
		var fixture = new ImportSessionTestFixture();
		fixture.expectSource().anyTimes();
		expect(fixture.references.findByIdentifier("ref:1")).andReturn(Optional.empty());
		expect(fixture.images.findByIdentifier("img:1")).andReturn(Optional.empty());
		fixture.replay();
		var handler = new ConceptHandler(fixture.session, null);
		var record = new ConceptRecord();
		record.setIdentifier("concept:1");
		record.setCreator("Creator");
		record.setAltLabel("Alt");
		record.setPrefLabel("Pref");
		record.setDefinition("Definition");
		record.setSourceIdentifier("ref:1");
		record.setPrefSymbolIdentifier("img:1");
		var concept = handler.create(record);
		assertEquals("concept:1", concept.getIdentifier());
		assertEquals("Creator", concept.getCreator());
		assertEquals("Alt", concept.getAltLabel());
		assertEquals("Pref", concept.getPrefLabel());
		assertEquals("Definition", concept.getDefinition());
		assertEquals("ref:1", concept.getSource().getIdentifier());
		assertSame(fixture.source, concept.getSource().getAuthority());
		assertEquals("img:1", concept.getPrefSymbol().getIdentifier());
		assertSame(fixture.source, concept.getPrefSymbol().getAuthority());
		record.setSourceIdentifier(null);
		record.setPrefSymbolIdentifier(null);
		record.setPrefLabel("Changed");
		handler.update(concept, record);
		assertEquals("Changed", concept.getPrefLabel());
		assertNull(concept.getSource());
		assertNull(concept.getPrefSymbol());
		fixture.verify();
	}

	@Test
	public void testImageHandlerCreateUpdateAndTaxonLink() {
		var fixture = new ImportSessionTestFixture();
		fixture.replay();
		var handler = new ImageHandler(fixture.session, null);
		var record = new ImageRecord();
		record.setIdentifier("img:1");
		record.setAudience("Audience");
		record.setContributor("Contributor");
		record.setCreator("Creator");
		record.setDescription("Description");
		record.setFormat(MediaFormat.jpg);
		record.setSubject("Subject");
		record.setLatitude(10.5);
		record.setLongitude(20.5);
		record.setReferences("References");
		record.setTitle("Title");
		record.setOwner("Owner");
		record.setAssociatedObservationReference("Observation");
		record.setAssociatedSpecimenReference("Specimen");
		record.setCaption("Caption");
		record.setTaxonCoverageIdentifier("coverage:1");
		record.setAccessUri("http://example.com/image.jpg");
		record.setProviderManagedId("provider:1");
		record.setType(MediaType.Image);
		record.setWorldRegion("World");
		record.setCountryCode("GB");
		record.setCountryName("United Kingdom");
		record.setProvinceState("State");
		record.setSublocation("Sublocation");
		record.setPixelXDimension(100);
		record.setPixelYDimension(200);
		record.setRating(1.0);
		record.setSubjectCategoryVocabulary("Vocabulary");
		record.setSource("Source");
		var image = handler.create(record);
		assertEquals("img:1", image.getIdentifier());
		assertEquals("Audience", image.getAudience());
		assertEquals("Contributor", image.getContributor());
		assertEquals("Creator", image.getCreator());
		assertEquals("Description", image.getDescription());
		assertEquals(MediaFormat.jpg, image.getFormat());
		assertEquals("Subject", image.getSubject());
		assertEquals(10.5, image.getLatitude());
		assertEquals(20.5, image.getLongitude());
		assertEquals("References", image.getReferences());
		assertEquals("Title", image.getTitle());
		assertEquals("Owner", image.getOwner());
		assertEquals("Observation", image.getAssociatedObservationReference());
		assertEquals("Specimen", image.getAssociatedSpecimenReference());
		assertEquals("Caption", image.getCaption());
		assertEquals("coverage:1", image.getTaxonCoverage().getIdentifier());
		assertEquals("http://example.com/image.jpg", image.getAccessUri());
		assertEquals("provider:1", image.getProviderManagedId());
		assertEquals(MediaType.Image, image.getType());
		assertEquals("World", image.getWorldRegion());
		assertEquals("GB", image.getCountryCode());
		assertEquals("United Kingdom", image.getCountryName());
		assertEquals("State", image.getProvinceState());
		assertEquals("Sublocation", image.getSublocation());
		assertEquals(100, image.getPixelXDimension());
		assertEquals(200, image.getPixelYDimension());
		assertEquals(1.0, image.getRating());
		assertEquals("Vocabulary", image.getSubjectCategoryVocabulary());
		assertEquals("Source", image.getSource());
		var taxon = new Taxon();
		handler.linkTaxon(image, taxon);
		assertSame(taxon, image.getTaxon());
		assertTrue(image.getTaxa().contains(taxon));
		record.setTitle("Changed");
		record.setTaxonCoverageIdentifier(null);
		handler.update(image, record);
		assertEquals("Changed", image.getTitle());
		assertNull(image.getTaxonCoverage());
		fixture.verify();
	}

}
