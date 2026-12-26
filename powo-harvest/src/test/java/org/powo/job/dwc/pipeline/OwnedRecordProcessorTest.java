package org.powo.job.dwc.pipeline;

import static org.easymock.EasyMock.expect;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;

import org.easymock.EasyMock;
import org.joda.time.DateTime;
import org.junit.jupiter.api.Test;
import org.powo.job.dwc.description.DescriptionHandler;
import org.powo.job.dwc.description.DescriptionRecord;
import org.powo.job.dwc.exception.DarwinCoreProcessingException;
import org.powo.model.Description;
import org.powo.model.Taxon;
import org.powo.model.constants.DescriptionType;
import org.powo.persistence.repository.DescriptionRepository;

public class OwnedRecordProcessorTest {

	private Taxon taxon(String identifier) {
		var taxon = new Taxon();
		taxon.setIdentifier(identifier);
		return taxon;
	}

	private DescriptionRecord description(String identifier) {
		var record = new DescriptionRecord();
		record.setIdentifier(identifier);
		record.setTaxonIdentifier("taxon:1");
		record.setTypes(new TreeSet<>(List.of(DescriptionType.use)));
		record.setDescription("Description text");
		return record;
	}

	private OwnedRecordProcessor<Description, DescriptionRecord> processor(ImportSessionTestFixture fixture,
			DescriptionRepository descriptions) {
		return new OwnedRecordProcessor<>(fixture.session,
				new DescriptionHandler(fixture.session, descriptions));
	}

	@Test
	public void testCreatesNewDescription() throws Exception {
		var fixture = new ImportSessionTestFixture();
		var descriptions = (DescriptionRepository) EasyMock.createMock(DescriptionRepository.class);
		var persistedTaxon = taxon("taxon:1");
		var incoming = description("desc:1");
		expect(fixture.taxa.findByIdentifier("taxon:1")).andReturn(Optional.of(persistedTaxon));
		fixture.expectSource();
		expect(descriptions.findByIdentifier("desc:1")).andReturn(Optional.empty());
		fixture.replay();
		EasyMock.replay(descriptions);
		var result = processor(fixture, descriptions).process(incoming);
		assertEquals("desc:1", result.getIdentifier());
		assertEquals("Description text", result.getDescription());
		assertSame(persistedTaxon, result.getTaxon());
		assertSame(fixture.source, result.getAuthority());
		assertTrue(persistedTaxon.getAuthorities().contains(fixture.source));
		fixture.verify();
		EasyMock.verify(descriptions);
	}

	@Test
	public void testUpdatesExistingDescription() throws Exception {
		var fixture = new ImportSessionTestFixture();
		var descriptions = (DescriptionRepository) EasyMock.createMock(DescriptionRepository.class);
		var persistedTaxon = taxon("taxon:1");
		var persisted = new Description();
		persisted.setIdentifier("desc:1");
		persisted.setTaxon(persistedTaxon);
		persisted.setAuthority(fixture.source);
		persisted.setDescription("Old text");
		persisted.setModified(new DateTime(1000));
		var incoming = description("desc:1");
		incoming.setDescription("New text");
		incoming.getCommonFields().setModified(new DateTime(2000));
		incoming.getCommonFields().setAccessRights("access");
		expect(fixture.taxa.findByIdentifier("taxon:1")).andReturn(Optional.of(persistedTaxon));
		fixture.expectSource();
		expect(descriptions.findByIdentifier("desc:1")).andReturn(Optional.of(persisted));
		fixture.replay();
		EasyMock.replay(descriptions);
		var result = processor(fixture, descriptions).process(incoming);
		assertSame(persisted, result);
		assertEquals("New text", persisted.getDescription());
		assertEquals(new DateTime(2000), persisted.getModified());
		assertEquals("access", persisted.getAccessRights());
		assertSame(persistedTaxon, persisted.getTaxon());
		fixture.verify();
		EasyMock.verify(descriptions);
	}

	@Test
	public void testSkipsUnmodifiedDescriptionAndBindsIt() throws Exception {
		var fixture = new ImportSessionTestFixture();
		var descriptions = (DescriptionRepository) EasyMock.createMock(DescriptionRepository.class);
		var persistedTaxon = taxon("taxon:1");
		var persisted = new Description();
		persisted.setIdentifier("desc:1");
		persisted.setTaxon(persistedTaxon);
		persisted.setAuthority(fixture.source);
		persisted.setDescription("Old text");
		persisted.setModified(new DateTime(2000));
		var incoming = description("desc:1");
		incoming.setDescription("New text");
		incoming.getCommonFields().setModified(new DateTime(1000));
		expect(fixture.taxa.findByIdentifier("taxon:1")).andReturn(Optional.of(persistedTaxon)).times(2);
		fixture.expectSource();
		expect(descriptions.findByIdentifier("desc:1")).andReturn(Optional.of(persisted));
		fixture.replay();
		EasyMock.replay(descriptions);
		var processor = processor(fixture, descriptions);
		var result = processor.process(incoming);
		assertSame(persisted, result);
		assertEquals("Old text", persisted.getDescription());
		assertNull(processor.process(description("desc:1")));
		fixture.verify();
		EasyMock.verify(descriptions);
	}

	@Test
	public void testMissingTaxonThrows() {
		var fixture = new ImportSessionTestFixture();
		var descriptions = (DescriptionRepository) EasyMock.createMock(DescriptionRepository.class);
		expect(fixture.taxa.findByIdentifier("taxon:1")).andReturn(Optional.empty());
		fixture.replay();
		EasyMock.replay(descriptions);
		var processor = processor(fixture, descriptions);
		assertThrows(DarwinCoreProcessingException.class,
				() -> processor.process(description("desc:1")));
		fixture.verify();
		EasyMock.verify(descriptions);
	}

	@Test
	public void testValidationRunsBeforeLookup() {
		var fixture = new ImportSessionTestFixture();
		var descriptions = (DescriptionRepository) EasyMock.createMock(DescriptionRepository.class);
		var persistedTaxon = taxon("taxon:1");
		var incoming = description("desc:1");
		incoming.setTypes(null);
		expect(fixture.taxa.findByIdentifier("taxon:1")).andReturn(Optional.of(persistedTaxon));
		fixture.expectSource();
		fixture.replay();
		EasyMock.replay(descriptions);
		var processor = processor(fixture, descriptions);
		assertThrows(DarwinCoreProcessingException.class, () -> processor.process(incoming));
		fixture.verify();
		EasyMock.verify(descriptions);
	}

	@Test
	public void testWrongAuthorityThrows() {
		var fixture = new ImportSessionTestFixture();
		var descriptions = (DescriptionRepository) EasyMock.createMock(DescriptionRepository.class);
		var persistedTaxon = taxon("taxon:1");
		var persisted = new Description();
		persisted.setIdentifier("desc:1");
		persisted.setTaxon(persistedTaxon);
		persisted.setAuthority(fixture.otherOrganisation("other"));
		expect(fixture.taxa.findByIdentifier("taxon:1")).andReturn(Optional.of(persistedTaxon));
		fixture.expectSource();
		expect(descriptions.findByIdentifier("desc:1")).andReturn(Optional.of(persisted));
		fixture.replay();
		EasyMock.replay(descriptions);
		var processor = processor(fixture, descriptions);
		assertThrows(DarwinCoreProcessingException.class,
				() -> processor.process(description("desc:1")));
		fixture.verify();
		EasyMock.verify(descriptions);
	}

	@Test
	public void testCreateResolvesReferences() throws Exception {
		var fixture = new ImportSessionTestFixture();
		var descriptions = (DescriptionRepository) EasyMock.createMock(DescriptionRepository.class);
		var persistedTaxon = taxon("taxon:1");
		var incoming = description("desc:1");
		incoming.getReferenceIdentifiers().add("ref:1");
		incoming.getReferenceIdentifiers().add("ref:2");
		expect(fixture.taxa.findByIdentifier("taxon:1")).andReturn(Optional.of(persistedTaxon));
		fixture.expectSource();
		expect(descriptions.findByIdentifier("desc:1")).andReturn(Optional.empty());
		expect(fixture.references.findByIdentifier("ref:1")).andReturn(Optional.empty());
		expect(fixture.references.findByIdentifier("ref:2")).andReturn(Optional.empty());
		fixture.replay();
		EasyMock.replay(descriptions);
		var processor = processor(fixture, descriptions);
		var result = processor.process(incoming);
		assertEquals(2, result.getReferences().size());
		for (var reference : result.getReferences()) {
			assertSame(fixture.source, reference.getAuthority());
			assertTrue(Set.of("ref:1", "ref:2").contains(reference.getIdentifier()));
		}
		fixture.verify();
		EasyMock.verify(descriptions);
	}

}
