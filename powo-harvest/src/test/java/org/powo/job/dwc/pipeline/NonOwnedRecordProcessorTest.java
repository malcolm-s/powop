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
import org.powo.model.Image;
import org.powo.model.Taxon;
import org.powo.model.constants.MediaFormat;
import org.powo.persistence.repository.ImageRepository;

public class NonOwnedRecordProcessorTest {

	private Taxon taxon(String identifier) {
		var taxon = new Taxon();
		taxon.setIdentifier(identifier);
		return taxon;
	}

	private ImageRecord image(String identifier, String taxonIdentifier) {
		var record = new ImageRecord();
		record.setIdentifier(identifier);
		record.getTaxonIdentifiers().add(taxonIdentifier);
		return record;
	}

	private NonOwnedRecordProcessor<Image, ImageRecord> processor(ImportContextTestFixture fixture,
			ImageRepository repository) {
		return new NonOwnedRecordProcessor<>(fixture.context, new ImageHandler(fixture.context, repository));
	}

	@Test
	public void testUpdatesExistingImageAndAddsTaxon() throws Exception {
		var fixture = new ImportContextTestFixture();
		var repository = (ImageRepository) EasyMock.createMock(ImageRepository.class);
		var persistedTaxon = taxon("taxon:1");
		var persisted = new Image();
		persisted.setIdentifier("img:1");
		persisted.setAuthority(fixture.source);
		persisted.setTitle("Old title");
		persisted.setModified(new DateTime(1000));
		var incoming = image("img:1", "taxon:1");
		incoming.setTitle("New title");
		incoming.getCommonFields().setModified(new DateTime(2000));
		expect(fixture.taxa.findByIdentifier("taxon:1")).andReturn(Optional.of(persistedTaxon));
		fixture.expectSource();
		expect(repository.findByIdentifier("img:1")).andReturn(Optional.of(persisted));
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
	public void testUnmodifiedImageStillAddsNewTaxon() throws Exception {
		var fixture = new ImportContextTestFixture();
		var repository = (ImageRepository) EasyMock.createMock(ImageRepository.class);
		var oldTaxon = taxon("taxon:0");
		var newTaxon = taxon("taxon:1");
		var persisted = new Image();
		persisted.setIdentifier("img:1");
		persisted.getTaxa().add(oldTaxon);
		persisted.setAuthority(fixture.source);
		persisted.setTitle("Old title");
		persisted.setModified(new DateTime(2000));
		var incoming = image("img:1", "taxon:1");
		incoming.setTitle("New title");
		incoming.getCommonFields().setModified(new DateTime(1000));
		expect(fixture.taxa.findByIdentifier("taxon:1")).andReturn(Optional.of(newTaxon));
		fixture.expectSource();
		expect(repository.findByIdentifier("img:1")).andReturn(Optional.of(persisted));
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
	public void testCreatesImageAndSkipsBoundDuplicate() throws Exception {
		var fixture = new ImportContextTestFixture();
		var repository = (ImageRepository) EasyMock.createMock(ImageRepository.class);
		var persistedTaxon = taxon("taxon:1");
		var incoming = image("img:1", "taxon:1");
		expect(fixture.taxa.findByIdentifier("taxon:1")).andReturn(Optional.of(persistedTaxon)).times(2);
		fixture.expectSource();
		expect(repository.findByIdentifier("img:1")).andReturn(Optional.empty());
		fixture.replay();
		EasyMock.replay(repository);
		var processor = processor(fixture, repository);
		var result = processor.process(incoming);
		assertEquals("img:1", result.getIdentifier());
		assertSame(fixture.source, result.getAuthority());
		assertTrue(result.getTaxa().contains(persistedTaxon));
		assertSame(result, fixture.context.lookup(ImageRecord.class, "img:1"));
		assertNull(processor.process(image("img:1", "taxon:1")));
		fixture.verify();
		EasyMock.verify(repository);
	}

	@Test
	public void testMissingTaxonThrows() {
		var fixture = new ImportContextTestFixture();
		var repository = (ImageRepository) EasyMock.createMock(ImageRepository.class);
		expect(fixture.taxa.findByIdentifier("taxon:1")).andReturn(Optional.empty());
		fixture.replay();
		EasyMock.replay(repository);
		var processor = processor(fixture, repository);
		assertThrows(DarwinCoreProcessingException.class,
				() -> processor.process(image("img:1", "taxon:1")));
		fixture.verify();
		EasyMock.verify(repository);
	}

	@Test
	public void testWrongAuthorityThrows() {
		var fixture = new ImportContextTestFixture();
		var repository = (ImageRepository) EasyMock.createMock(ImageRepository.class);
		var persistedTaxon = taxon("taxon:1");
		var persisted = new Image();
		persisted.setIdentifier("img:1");
		persisted.setAuthority(fixture.otherOrganisation("other"));
		expect(fixture.taxa.findByIdentifier("taxon:1")).andReturn(Optional.of(persistedTaxon));
		fixture.expectSource();
		expect(repository.findByIdentifier("img:1")).andReturn(Optional.of(persisted));
		fixture.replay();
		EasyMock.replay(repository);
		var processor = processor(fixture, repository);
		assertThrows(DarwinCoreProcessingException.class,
				() -> processor.process(image("img:1", "taxon:1")));
		fixture.verify();
		EasyMock.verify(repository);
	}

	@Test
	public void testImageFilterSkipsNonImageBeforeLoadingTaxon() throws Exception {
		var fixture = new ImportContextTestFixture();
		var repository = (ImageRepository) EasyMock.createMock(ImageRepository.class);
		fixture.replay();
		EasyMock.replay(repository);
		var processor = new NonOwnedRecordProcessor<>(fixture.context,
				new ImageHandler(fixture.context, repository));
		var record = new ImageRecord();
		record.setIdentifier("img:1");
		record.setFormat(MediaFormat.txt);
		assertNull(processor.process(record));
		fixture.verify();
		EasyMock.verify(repository);
	}

}
