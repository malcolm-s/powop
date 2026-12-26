package org.powo.job.dwc.pipeline;

import static org.easymock.EasyMock.expect;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;

import org.easymock.EasyMock;
import org.joda.time.DateTime;
import org.junit.jupiter.api.Test;
import org.powo.job.dwc.exception.DarwinCoreProcessingException;
import org.powo.job.dwc.image.ImageHandler;
import org.powo.job.dwc.image.ImageRecord;
import org.powo.job.dwc.reference.ReferenceHandler;
import org.powo.job.dwc.reference.ReferenceRecord;
import org.powo.model.Reference;
import org.powo.model.Taxon;
import org.powo.model.constants.MediaFormat;
import org.powo.persistence.repository.ImageRepository;
import org.powo.persistence.repository.ReferenceRepository;

public class NonOwnedRecordProcessorTest {

	private Taxon taxon(String identifier) {
		var taxon = new Taxon();
		taxon.setIdentifier(identifier);
		return taxon;
	}

	private ReferenceRecord reference(String identifier, String taxonIdentifier) {
		var record = new ReferenceRecord();
		record.setIdentifier(identifier);
		record.getTaxonIdentifiers().add(taxonIdentifier);
		return record;
	}

	private NonOwnedRecordProcessor<Reference, ReferenceRecord> processor(ImportSessionTestFixture fixture,
			ReferenceRepository repository) {
		return new NonOwnedRecordProcessor<>(fixture.session, new ReferenceHandler(repository));
	}

	@Test
	public void testUpdatesExistingReferenceAndAddsTaxon() throws Exception {
		var fixture = new ImportSessionTestFixture();
		var repository = (ReferenceRepository) EasyMock.createMock(ReferenceRepository.class);
		var persistedTaxon = taxon("taxon:1");
		var persisted = new Reference();
		persisted.setIdentifier("ref:1");
		persisted.setAuthority(fixture.source);
		persisted.setTitle("Old title");
		persisted.setModified(new DateTime(1000));
		var incoming = reference("ref:1", "taxon:1");
		incoming.setTitle("New title");
		incoming.getCommonFields().setModified(new DateTime(2000));
		expect(fixture.taxa.findByIdentifierNoFlush("taxon:1")).andReturn(Optional.of(persistedTaxon));
		fixture.expectSource();
		expect(repository.findByIdentifierNoFlush("ref:1")).andReturn(Optional.of(persisted));
		fixture.replay();
		EasyMock.replay(repository);
		var result = processor(fixture, repository).process(incoming);
		assertSame(persisted, result);
		assertEquals("New title", persisted.getTitle());
		assertTrue(persisted.getTaxa().contains(persistedTaxon));
		fixture.verify();
		EasyMock.verify(repository);
	}

	@Test
	public void testUnmodifiedReferenceStillAddsNewTaxon() throws Exception {
		var fixture = new ImportSessionTestFixture();
		var repository = (ReferenceRepository) EasyMock.createMock(ReferenceRepository.class);
		var oldTaxon = taxon("taxon:0");
		var newTaxon = taxon("taxon:1");
		var persisted = new Reference();
		persisted.setIdentifier("ref:1");
		persisted.getTaxa().add(oldTaxon);
		persisted.setAuthority(fixture.source);
		persisted.setTitle("Old title");
		persisted.setModified(new DateTime(2000));
		var incoming = reference("ref:1", "taxon:1");
		incoming.setTitle("New title");
		incoming.getCommonFields().setModified(new DateTime(1000));
		expect(fixture.taxa.findByIdentifierNoFlush("taxon:1")).andReturn(Optional.of(newTaxon));
		fixture.expectSource();
		expect(repository.findByIdentifierNoFlush("ref:1")).andReturn(Optional.of(persisted));
		fixture.replay();
		EasyMock.replay(repository);
		var result = processor(fixture, repository).process(incoming);
		assertSame(persisted, result);
		assertEquals("Old title", persisted.getTitle());
		assertTrue(persisted.getTaxa().contains(oldTaxon));
		assertTrue(persisted.getTaxa().contains(newTaxon));
		fixture.verify();
		EasyMock.verify(repository);
	}

	@Test
	public void testCreatesReferenceAndSkipsBoundDuplicate() throws Exception {
		var fixture = new ImportSessionTestFixture();
		var repository = (ReferenceRepository) EasyMock.createMock(ReferenceRepository.class);
		var persistedTaxon = taxon("taxon:1");
		var incoming = reference("ref:1", "taxon:1");
		incoming.setBibliographicCitation("A citation");
		expect(fixture.taxa.findByIdentifierNoFlush("taxon:1")).andReturn(Optional.of(persistedTaxon)).times(2);
		fixture.expectSource();
		expect(repository.findByIdentifierNoFlush("ref:1")).andReturn(Optional.empty());
		fixture.replay();
		EasyMock.replay(repository);
		var processor = processor(fixture, repository);
		var result = processor.process(incoming);
		assertEquals("ref:1", result.getIdentifier());
		assertSame(fixture.source, result.getAuthority());
		assertSame(result, fixture.session.lookup(ReferenceRecord.class, "ref:1"));
		assertSame(result, fixture.session.lookup(ReferenceRecord.class, "A citation"));
		assertNull(processor.process(reference("ref:1", "taxon:1")));
		fixture.verify();
		EasyMock.verify(repository);
	}

	@Test
	public void testMissingTaxonThrows() {
		var fixture = new ImportSessionTestFixture();
		var repository = (ReferenceRepository) EasyMock.createMock(ReferenceRepository.class);
		expect(fixture.taxa.findByIdentifierNoFlush("taxon:1")).andReturn(Optional.empty());
		fixture.replay();
		EasyMock.replay(repository);
		var processor = processor(fixture, repository);
		assertThrows(DarwinCoreProcessingException.class,
				() -> processor.process(reference("ref:1", "taxon:1")));
		fixture.verify();
		EasyMock.verify(repository);
	}

	@Test
	public void testWrongAuthorityThrows() {
		var fixture = new ImportSessionTestFixture();
		var repository = (ReferenceRepository) EasyMock.createMock(ReferenceRepository.class);
		var persistedTaxon = taxon("taxon:1");
		var persisted = new Reference();
		persisted.setIdentifier("ref:1");
		persisted.setAuthority(fixture.otherOrganisation("other"));
		expect(fixture.taxa.findByIdentifierNoFlush("taxon:1")).andReturn(Optional.of(persistedTaxon));
		fixture.expectSource();
		expect(repository.findByIdentifierNoFlush("ref:1")).andReturn(Optional.of(persisted));
		fixture.replay();
		EasyMock.replay(repository);
		var processor = processor(fixture, repository);
		assertThrows(DarwinCoreProcessingException.class,
				() -> processor.process(reference("ref:1", "taxon:1")));
		fixture.verify();
		EasyMock.verify(repository);
	}

	@Test
	public void testImageFilterSkipsNonImageBeforeLoadingTaxon() throws Exception {
		var fixture = new ImportSessionTestFixture();
		var repository = (ImageRepository) EasyMock.createMock(ImageRepository.class);
		fixture.replay();
		EasyMock.replay(repository);
		var processor = new NonOwnedRecordProcessor<>(fixture.session,
				new ImageHandler(fixture.session, repository));
		var record = new ImageRecord();
		record.setIdentifier("img:1");
		record.setFormat(MediaFormat.txt);
		assertNull(processor.process(record));
		fixture.verify();
		EasyMock.verify(repository);
	}

}
