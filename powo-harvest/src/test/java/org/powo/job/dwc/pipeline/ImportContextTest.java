package org.powo.job.dwc.pipeline;

import static org.easymock.EasyMock.expect;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;

import org.joda.time.DateTime;
import org.junit.jupiter.api.Test;
import org.powo.job.dwc.exception.DarwinCoreProcessingException;
import org.powo.model.Image;
import org.powo.model.Reference;
import org.powo.model.Taxon;
import org.powo.model.constants.RecordType;
import org.powo.model.exception.NotFoundException;

public class ImportContextTest {

	@Test
	public void testSourceIsLoadedOnce() {
		var fixture = new ImportContextTestFixture();
		fixture.expectSource();
		fixture.replay();
		assertSame(fixture.source, fixture.context.source());
		assertSame(fixture.source, fixture.context.source());
		fixture.verify();
	}

	@Test
	public void testMissingSourceThrows() {
		var fixture = new ImportContextTestFixture();
		expect(fixture.organisations.findByIdentifier(ImportContextTestFixture.SOURCE_IDENTIFIER))
				.andReturn(Optional.empty());
		fixture.replay();
		assertThrows(NotFoundException.class, () -> fixture.context.source());
		fixture.verify();
	}

	@Test
	public void testMissingResourceParameterMeansNoResource() {
		var fixture = new ImportContextTestFixture();
		fixture.replay();
		assertNull(fixture.context.resource());
		fixture.verify();
	}

	@Test
	public void testResourceIsLoadedOnce() {
		var fixture = new ImportContextTestFixture("resource.identifier", "resource:1");
		var resource = fixture.resource("resource:1");
		expect(fixture.resources.findByIdentifier("resource:1")).andReturn(Optional.of(resource));
		fixture.replay();
		assertSame(resource, fixture.context.resource());
		assertSame(resource, fixture.context.resource());
		fixture.verify();
	}

	@Test
	public void testTaxonLookupsHandleNullAndMissing() {
		var fixture = new ImportContextTestFixture();
		var taxon = new Taxon();
		taxon.setIdentifier("taxon:1");
		expect(fixture.taxa.findByIdentifier("taxon:1")).andReturn(Optional.of(taxon));
		expect(fixture.taxa.findByIdentifier("taxon:2")).andReturn(Optional.empty());
		fixture.replay();
		assertNull(fixture.context.taxon(null));
		assertSame(taxon, fixture.context.taxon("taxon:1"));
		assertNull(fixture.context.taxon("taxon:2"));
		fixture.verify();
	}

	@Test
	public void testCheckAuthorityAcceptsSourceAndRejectsOther() {
		var fixture = new ImportContextTestFixture();
		fixture.expectSource().anyTimes();
		fixture.replay();
		fixture.context.nextLineNumber();
		fixture.context.checkAuthority(RecordType.Taxon, fixture.source);
		assertThrows(DarwinCoreProcessingException.class, () -> fixture.context.checkAuthority(
				RecordType.Taxon, fixture.otherOrganisation("other")));
		fixture.verify();
	}

	@Test
	public void testIsUnmodifiedHonoursFlagAndDates() {
		var fixture = new ImportContextTestFixture();
		fixture.replay();
		var persisted = new Taxon();
		var incoming = new CommonFields();
		persisted.setModified(new DateTime(2000));
		incoming.setModified(new DateTime(1000));
		assertTrue(fixture.context.isUnmodified(persisted, incoming));
		incoming.setModified(new DateTime(3000));
		assertFalse(fixture.context.isUnmodified(persisted, incoming));
		incoming.setModified(null);
		assertFalse(fixture.context.isUnmodified(persisted, incoming));
		persisted.setModified(null);
		incoming.setModified(new DateTime(1000));
		assertFalse(fixture.context.isUnmodified(persisted, incoming));
		fixture.verify();

		var disabled = new ImportContextTestFixture("skip.unmodified", "false");
		disabled.replay();
		persisted.setModified(new DateTime(2000));
		incoming.setModified(new DateTime(1000));
		assertFalse(disabled.context.isUnmodified(persisted, incoming));
		disabled.verify();
	}

	@Test
	public void testCopyCommonFields() {
		var fixture = new ImportContextTestFixture();
		fixture.replay();
		var persisted = new Taxon();
		var incoming = new CommonFields();
		var created = new DateTime(1000);
		var modified = new DateTime(2000);
		incoming.setAccessRights("rights");
		incoming.setCreated(created);
		incoming.setLicense("license");
		incoming.setModified(modified);
		incoming.setRights("rights");
		incoming.setRightsHolder("holder");
		fixture.context.copyCommonFields(persisted, incoming);
		assertEquals("rights", persisted.getAccessRights());
		assertEquals(created, persisted.getCreated());
		assertEquals("license", persisted.getLicense());
		assertEquals(modified, persisted.getModified());
		assertEquals("rights", persisted.getRights());
		assertEquals("holder", persisted.getRightsHolder());
		fixture.verify();
	}

	@Test
	public void testValidateThrowsForInvalidRecord() {
		var fixture = new ImportContextTestFixture();
		fixture.replay();
		var taxon = new Taxon();
		taxon.setIdentifier("taxon");
		taxon.setScientificName("x".repeat(130));
		assertThrows(DarwinCoreProcessingException.class, () -> fixture.context.validate(taxon));
		fixture.verify();
	}

	@Test
	public void testLookupAndStoreArePerTypeAndClearOnChunk() {
		var fixture = new ImportContextTestFixture();
		fixture.stepExecution.getJobExecution().getExecutionContext().put("dummy", "value");
		fixture.replay();
		var taxon = new Taxon();
		fixture.context.store(Taxon.class, "key", taxon);
		assertSame(taxon, fixture.context.lookup(Taxon.class, "key"));
		assertNull(fixture.context.lookup(Image.class, "key"));
		fixture.context.beforeChunk((org.springframework.batch.core.scope.context.ChunkContext) null);
		assertNull(fixture.context.lookup(Taxon.class, "key"));
		fixture.verify();
	}

	@Test
	public void testResolveReferenceCreatesMissingReferenceAndCachesIt() {
		var fixture = new ImportContextTestFixture();
		fixture.expectSource();
		expect(fixture.references.findByIdentifier("ref:1")).andReturn(Optional.empty());
		fixture.replay();
		assertNull(fixture.context.resolveReference(null));
		assertNull(fixture.context.resolveReference(" "));
		var reference = fixture.context.resolveReference("ref:1");
		assertEquals("ref:1", reference.getIdentifier());
		assertSame(fixture.source, reference.getAuthority());
		assertSame(reference, fixture.context.resolveReference("ref:1"));
		fixture.verify();
	}

	@Test
	public void testResolveReferenceReturnsPersistedReference() {
		var fixture = new ImportContextTestFixture();
		var persisted = new Reference();
		expect(fixture.references.findByIdentifier("ref:1")).andReturn(Optional.of(persisted));
		fixture.replay();
		assertSame(persisted, fixture.context.resolveReference("ref:1"));
		fixture.verify();
	}

	@Test
	public void testResolveImageCreatesMissingImage() {
		var fixture = new ImportContextTestFixture();
		fixture.expectSource();
		expect(fixture.images.findByIdentifier("img:1")).andReturn(Optional.empty());
		fixture.replay();
		var image = fixture.context.resolveImage("img:1");
		assertEquals("img:1", image.getIdentifier());
		assertSame(fixture.source, image.getAuthority());
		assertSame(image, fixture.context.resolveImage("img:1"));
		fixture.verify();
	}

	@Test
	public void testHasImportedRowsChecksOtherSteps() {
		var fixture = new ImportContextTestFixture();
		fixture.replay();
		var execution = fixture.stepExecution.getJobExecution();
		var previous = new org.springframework.batch.core.step.StepExecution("importCoreFile", execution);
		previous.setReadCount(0);
		execution.addStepExecution(previous);
		assertFalse(fixture.context.hasImportedRows());
		previous.setReadCount(1);
		assertTrue(fixture.context.hasImportedRows());
		fixture.verify();
	}

	@Test
	public void testReplaceReferencesResolvesAndClearsOldValues() {
		var fixture = new ImportContextTestFixture();
		fixture.expectSource();
		var old = new Reference();
		old.setIdentifier("old");
		expect(fixture.references.findByIdentifier("new:1")).andReturn(Optional.empty());
		var persisted = new Reference();
		expect(fixture.references.findByIdentifier("new:2")).andReturn(Optional.of(persisted));
		fixture.replay();
		var target = new HashSet<>(List.of(old));
		fixture.context.replaceReferences(target, List.of("new:1", "new:2"));
		assertEquals(2, target.size());
		assertFalse(target.contains(old));
		assertTrue(target.stream().anyMatch(reference -> "new:1".equals(reference.getIdentifier())));
		assertTrue(target.contains(persisted));
		fixture.verify();
	}

}
