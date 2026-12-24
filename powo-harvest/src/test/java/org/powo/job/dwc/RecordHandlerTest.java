package org.powo.job.dwc;

import static org.easymock.EasyMock.expect;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;

import org.easymock.EasyMock;
import org.junit.jupiter.api.Test;
import org.powo.job.dwc.concept.ConceptHandler;
import org.powo.job.dwc.image.ImageHandler;
import org.powo.job.dwc.pipeline.ImportSessionTestFixture;
import org.powo.job.dwc.reference.ReferenceHandler;
import org.powo.job.dwc.typeandspecimen.TypeAndSpecimenHandler;
import org.powo.model.Concept;
import org.powo.model.Image;
import org.powo.model.Reference;
import org.powo.model.TypeAndSpecimen;
import org.powo.model.constants.MediaFormat;
import org.powo.persistence.repository.ConceptRepository;
import org.powo.persistence.repository.ImageRepository;
import org.powo.persistence.repository.ReferenceRepository;
import org.powo.persistence.repository.TypeAndSpecimenRepository;

public class RecordHandlerTest {

	@Test
	public void testReferenceHandlerLooksUpByIdentifierBeforeCitation() {
		var repository = (ReferenceRepository) EasyMock.createMock(ReferenceRepository.class);
		var handler = new ReferenceHandler(repository);
		var persisted = new Reference();
		var reference = new Reference();
		reference.setIdentifier("ref:1");
		reference.setBibliographicCitation("citation");
		expect(repository.findByIdentifierNoFlush("ref:1")).andReturn(Optional.of(persisted));
		EasyMock.replay(repository);
		assertSame(persisted, handler.findPersisted(reference));
		assertNull(handler.findPersisted(new Reference()));
		EasyMock.verify(repository);
	}

	@Test
	public void testReferenceHandlerLookupByCitationAndEmptyKeys() {
		var repository = (ReferenceRepository) EasyMock.createMock(ReferenceRepository.class);
		var handler = new ReferenceHandler(repository);
		var persisted = new Reference();
		var reference = new Reference();
		reference.setBibliographicCitation("citation");
		expect(repository.findByBibliographicCitation("citation")).andReturn(Optional.of(persisted));
		EasyMock.replay(repository);
		assertSame(persisted, handler.findPersisted(reference));
		assertNull(handler.findPersisted(new Reference()));
		assertEquals("citation", handler.lookupKey(reference));
		assertEquals(List.of("citation"), handler.bindKeys(reference));
		reference.setIdentifier("ref:1");
		assertEquals("ref:1", handler.lookupKey(reference));
		assertEquals(List.of("ref:1", "citation"), handler.bindKeys(reference));
		EasyMock.verify(repository);
	}

	@Test
	public void testTypeAndSpecimenHandlerLooksUpByIdentifierOrCatalogNumber() {
		var repository = (TypeAndSpecimenRepository) EasyMock.createMock(TypeAndSpecimenRepository.class);
		var handler = new TypeAndSpecimenHandler(repository);
		var persisted = new TypeAndSpecimen();
		var record = new TypeAndSpecimen();
		record.setIdentifier("type:1");
		record.setCatalogNumber("cat:1");
		expect(repository.findByIdentifier("type:1")).andReturn(Optional.of(persisted));
		EasyMock.replay(repository);
		assertSame(persisted, handler.findPersisted(record));
		assertEquals("type:1", handler.lookupKey(record));
		assertEquals(List.of("type:1", "cat:1"), handler.bindKeys(record));
		record.setIdentifier(null);
		assertEquals("cat:1", handler.lookupKey(record));
		assertEquals(List.of("cat:1"), handler.bindKeys(record));
		assertNull(handler.findPersisted(new TypeAndSpecimen()));
		EasyMock.verify(repository);
	}

	@Test
	public void testTypeAndSpecimenHandlerLooksUpByCatalogNumber() {
		var repository = (TypeAndSpecimenRepository) EasyMock.createMock(TypeAndSpecimenRepository.class);
		var handler = new TypeAndSpecimenHandler(repository);
		var persisted = new TypeAndSpecimen();
		var record = new TypeAndSpecimen();
		record.setCatalogNumber("cat:1");
		expect(repository.findByCatalogNumber("cat:1")).andReturn(Optional.of(persisted));
		EasyMock.replay(repository);
		assertSame(persisted, handler.findPersisted(record));
		EasyMock.verify(repository);
	}

	@Test
	public void testImageHandlerFiltersNonImagesAndLooksUpByStrategy() {
		var fixture = new ImportSessionTestFixture();
		var repository = (ImageRepository) EasyMock.createMock(ImageRepository.class);
		var handler = new ImageHandler(fixture.session, repository);
		var image = new Image();
		assertFalse(handler.filter(image));
		image.setFormat(MediaFormat.jpg);
		assertFalse(handler.filter(image));
		image.setFormat(MediaFormat.txt);
		assertTrue(handler.filter(image));
		image.setIdentifier("img:1");
		assertEquals("img:1", handler.lookupKey(image));
		var persisted = new Image();
		expect(repository.findByIdentifier("img:1")).andReturn(Optional.of(persisted));
		EasyMock.replay(repository);
		assertSame(persisted, handler.findPersisted(image));
		assertNull(handler.findPersisted(new Image()));
		EasyMock.verify(repository);
	}

	@Test
	public void testConceptHandlerLooksUpByStrategy() {
		var fixture = new ImportSessionTestFixture();
		var repository = (ConceptRepository) EasyMock.createMock(ConceptRepository.class);
		var handler = new ConceptHandler(fixture.session, repository);
		var concept = new Concept();
		concept.setIdentifier("concept:1");
		var persisted = new Concept();
		expect(repository.findByIdentifier("concept:1")).andReturn(Optional.of(persisted));
		EasyMock.replay(repository);
		assertFalse(handler.filter(concept));
		assertSame(persisted, handler.findPersisted(concept));
		assertNull(handler.findPersisted(new Concept()));
		assertEquals("concept:1", handler.lookupKey(concept));
		assertEquals(List.of("concept:1"), handler.bindKeys(concept));
		EasyMock.verify(repository);
	}

}
