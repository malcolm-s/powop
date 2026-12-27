package org.powo.job.dwc.reference;

import static org.easymock.EasyMock.expect;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;

import org.easymock.EasyMock;
import org.joda.time.DateTime;
import org.junit.jupiter.api.Test;
import org.powo.job.dwc.exception.DarwinCoreProcessingException;
import org.powo.job.dwc.pipeline.ImportSessionTestFixture;
import org.powo.job.dwc.pipeline.ReferenceLink;
import org.powo.model.Reference;

public class ReferenceProcessingTest {

	private ReferenceRecord reference(String identifier, String taxonIdentifier) {
		var record = new ReferenceRecord();
		record.setIdentifier(identifier);
		record.setBibliographicCitation("A citation");
		record.getTaxonIdentifiers().add(taxonIdentifier);
		return record;
	}

	private ReferenceProcessor processor(ImportSessionTestFixture fixture) {
		return new ReferenceProcessor(fixture.session, new ReferenceHandler(fixture.references));
	}

	@Test
	public void testCreatesReferenceAndAddsPendingLink() throws Exception {
		var fixture = new ImportSessionTestFixture();
		var record = reference("ref:1", "taxon:1");
		expect(fixture.taxa.findIdByIdentifier("taxon:1")).andReturn(Optional.of(1L));
		fixture.expectSource();
		expect(fixture.references.findByIdentifierNoFlush("ref:1")).andReturn(Optional.empty());
		fixture.replay();
		var result = processor(fixture).process(record);
		assertEquals("ref:1", result.getIdentifier());
		assertSame(fixture.source, result.getAuthority());
		assertTrue(result.getTaxa().isEmpty());
		assertEquals(List.of(new ReferenceLink("ref:1", "taxon:1")), fixture.session.takeReferenceLinks());
		assertSame(result, fixture.session.lookup(ReferenceRecord.class, "ref:1"));
		assertSame(result, fixture.session.lookup(ReferenceRecord.class, "A citation"));
		fixture.verify();
	}

	@Test
	public void testUpdatesExistingReferenceAndAddsPendingLink() throws Exception {
		var fixture = new ImportSessionTestFixture();
		var persisted = new Reference();
		persisted.setIdentifier("ref:1");
		persisted.setAuthority(fixture.source);
		persisted.setTitle("Old title");
		persisted.setModified(new DateTime(1000));
		var incoming = reference("ref:1", "taxon:1");
		incoming.setTitle("New title");
		incoming.getCommonFields().setModified(new DateTime(2000));
		expect(fixture.taxa.findIdByIdentifier("taxon:1")).andReturn(Optional.of(1L));
		fixture.expectSource();
		expect(fixture.references.findByIdentifierNoFlush("ref:1")).andReturn(Optional.of(persisted));
		fixture.replay();
		var result = processor(fixture).process(incoming);
		assertSame(persisted, result);
		assertEquals("New title", persisted.getTitle());
		assertTrue(persisted.getTaxa().isEmpty());
		assertEquals(List.of(new ReferenceLink("ref:1", "taxon:1")), fixture.session.takeReferenceLinks());
		fixture.verify();
	}

	@Test
	public void testUnmodifiedReferenceStillAddsPendingLink() throws Exception {
		var fixture = new ImportSessionTestFixture();
		var persisted = new Reference();
		persisted.setIdentifier("ref:1");
		persisted.setAuthority(fixture.source);
		persisted.setTitle("Old title");
		persisted.setModified(new DateTime(2000));
		var incoming = reference("ref:1", "taxon:1");
		incoming.setTitle("New title");
		incoming.getCommonFields().setModified(new DateTime(1000));
		expect(fixture.taxa.findIdByIdentifier("taxon:1")).andReturn(Optional.of(1L));
		fixture.expectSource();
		expect(fixture.references.findByIdentifierNoFlush("ref:1")).andReturn(Optional.of(persisted));
		fixture.replay();
		var result = processor(fixture).process(incoming);
		assertSame(persisted, result);
		assertEquals("Old title", persisted.getTitle());
		assertTrue(persisted.getTaxa().isEmpty());
		assertEquals(List.of(new ReferenceLink("ref:1", "taxon:1")), fixture.session.takeReferenceLinks());
		fixture.verify();
	}

	@Test
	public void testBoundDuplicateReferenceAddsAnotherPendingLink() throws Exception {
		var fixture = new ImportSessionTestFixture();
		var first = reference("ref:1", "taxon:1");
		var second = reference("ref:1", "taxon:2");
		expect(fixture.taxa.findIdByIdentifier("taxon:1")).andReturn(Optional.of(1L));
		expect(fixture.taxa.findIdByIdentifier("taxon:2")).andReturn(Optional.of(2L));
		fixture.expectSource();
		expect(fixture.references.findByIdentifierNoFlush("ref:1")).andReturn(Optional.empty());
		fixture.replay();
		var processor = processor(fixture);
		var created = processor.process(first);
		assertNull(processor.process(second));
		assertTrue(created.getTaxa().isEmpty());
		assertEquals(List.of(
				new ReferenceLink("ref:1", "taxon:1"),
				new ReferenceLink("ref:1", "taxon:2")), fixture.session.takeReferenceLinks());
		fixture.verify();
	}

	@Test
	public void testMissingTaxonThrows() {
		var fixture = new ImportSessionTestFixture();
		expect(fixture.taxa.findIdByIdentifier("taxon:1")).andReturn(Optional.empty());
		fixture.replay();
		var processor = processor(fixture);
		assertThrows(DarwinCoreProcessingException.class,
				() -> processor.process(reference("ref:1", "taxon:1")));
		assertTrue(fixture.session.takeReferenceLinks().isEmpty());
		fixture.verify();
	}

	@Test
	public void testWrongAuthorityThrowsBeforeLink() {
		var fixture = new ImportSessionTestFixture();
		var persisted = new Reference();
		persisted.setIdentifier("ref:1");
		persisted.setAuthority(fixture.otherOrganisation("other"));
		expect(fixture.taxa.findIdByIdentifier("taxon:1")).andReturn(Optional.of(1L));
		fixture.expectSource();
		expect(fixture.references.findByIdentifierNoFlush("ref:1")).andReturn(Optional.of(persisted));
		fixture.replay();
		var processor = processor(fixture);
		assertThrows(DarwinCoreProcessingException.class,
				() -> processor.process(reference("ref:1", "taxon:1")));
		assertTrue(fixture.session.takeReferenceLinks().isEmpty());
		fixture.verify();
	}

	@Test
	public void testReferenceHandlerStillUsesNoFlushLookup() {
		var repository = (org.powo.persistence.repository.ReferenceRepository) EasyMock
				.createMock(org.powo.persistence.repository.ReferenceRepository.class);
		var persisted = new Reference();
		expect(repository.findByIdentifierNoFlush("ref:1")).andReturn(Optional.of(persisted));
		EasyMock.replay(repository);
		assertSame(persisted, new ReferenceHandler(repository).findPersisted(reference("ref:1", "taxon:1")));
		EasyMock.verify(repository);
	}

}
