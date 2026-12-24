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
import org.powo.job.dwc.exception.InvalidValuesException;
import org.powo.job.dwc.exception.WrongAuthorityException;
import org.powo.model.Image;
import org.powo.model.Reference;
import org.powo.model.Taxon;
import org.powo.model.constants.RecordType;
import org.powo.model.exception.NotFoundException;

public class ImportSessionTest {

	@Test
	public void testSourceIsLoadedOnce() {
		var fixture = new ImportSessionTestFixture();
		fixture.expectSource();
		fixture.replay();
		assertSame(fixture.source, fixture.session.source());
		assertSame(fixture.source, fixture.session.source());
		fixture.verify();
	}

	@Test
	public void testMissingSourceThrows() {
		var fixture = new ImportSessionTestFixture();
		expect(fixture.organisations.findByIdentifier(ImportSessionTestFixture.SOURCE_IDENTIFIER))
				.andReturn(Optional.empty());
		fixture.replay();
		assertThrows(NotFoundException.class, () -> fixture.session.source());
		fixture.verify();
	}

	@Test
	public void testMissingResourceParameterMeansNoResource() {
		var fixture = new ImportSessionTestFixture();
		fixture.replay();
		assertNull(fixture.session.resource());
		fixture.verify();
	}

	@Test
	public void testResourceIsLoadedOnce() {
		var fixture = new ImportSessionTestFixture("resource.identifier", "resource:1");
		var resource = fixture.resource("resource:1");
		expect(fixture.resources.findByIdentifier("resource:1")).andReturn(Optional.of(resource));
		fixture.replay();
		assertSame(resource, fixture.session.resource());
		assertSame(resource, fixture.session.resource());
		fixture.verify();
	}

	@Test
	public void testTaxonLookupsHandleNullAndMissing() {
		var fixture = new ImportSessionTestFixture();
		var taxon = new Taxon();
		taxon.setIdentifier("taxon:1");
		expect(fixture.taxa.findByIdentifier("taxon:1")).andReturn(Optional.of(taxon));
		expect(fixture.taxa.findByIdentifierNoFlush("taxon:2")).andReturn(Optional.empty());
		fixture.replay();
		assertNull(fixture.session.taxon(null));
		assertSame(taxon, fixture.session.taxon("taxon:1"));
		assertNull(fixture.session.taxonNoFlush("taxon:2"));
		fixture.verify();
	}

	@Test
	public void testCheckAuthorityAcceptsSourceAndRejectsOther() {
		var fixture = new ImportSessionTestFixture();
		fixture.expectSource().anyTimes();
		fixture.replay();
		fixture.session.nextLineNumber();
		fixture.session.checkAuthority(RecordType.Taxon, new Taxon(), fixture.source);
		assertThrows(WrongAuthorityException.class, () -> fixture.session.checkAuthority(
				RecordType.Taxon, new Taxon(), fixture.otherOrganisation("other")));
		fixture.verify();
	}

	@Test
	public void testIsUnmodifiedHonoursFlagAndDates() {
		var fixture = new ImportSessionTestFixture();
		fixture.replay();
		var persisted = new Taxon();
		var incoming = new Taxon();
		persisted.setModified(new DateTime(2000));
		incoming.setModified(new DateTime(1000));
		assertTrue(fixture.session.isUnmodified(persisted, incoming));
		incoming.setModified(new DateTime(3000));
		assertFalse(fixture.session.isUnmodified(persisted, incoming));
		incoming.setModified(null);
		assertFalse(fixture.session.isUnmodified(persisted, incoming));
		persisted.setModified(null);
		incoming.setModified(new DateTime(1000));
		assertFalse(fixture.session.isUnmodified(persisted, incoming));
		fixture.verify();

		var disabled = new ImportSessionTestFixture("skip.unmodified", "false");
		disabled.replay();
		persisted.setModified(new DateTime(2000));
		incoming.setModified(new DateTime(1000));
		assertFalse(disabled.session.isUnmodified(persisted, incoming));
		disabled.verify();
	}

	@Test
	public void testCopyCommonFields() {
		var fixture = new ImportSessionTestFixture();
		fixture.replay();
		var persisted = new Taxon();
		var incoming = new Taxon();
		var created = new DateTime(1000);
		var modified = new DateTime(2000);
		incoming.setAccessRights("rights");
		incoming.setCreated(created);
		incoming.setLicense("license");
		incoming.setModified(modified);
		incoming.setRights("rights");
		incoming.setRightsHolder("holder");
		fixture.session.copyCommonFields(persisted, incoming);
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
		var fixture = new ImportSessionTestFixture();
		fixture.replay();
		var taxon = new Taxon();
		taxon.setIdentifier("taxon");
		taxon.setScientificName("x".repeat(130));
		assertThrows(InvalidValuesException.class, () -> fixture.session.validate(taxon));
		fixture.verify();
	}

	@Test
	public void testLookupAndStoreArePerTypeAndClearOnChunk() {
		var fixture = new ImportSessionTestFixture();
		fixture.stepExecution.getJobExecution().getExecutionContext().put("dummy", "value");
		fixture.replay();
		var taxon = new Taxon();
		fixture.session.store(Taxon.class, "key", taxon);
		assertSame(taxon, fixture.session.lookup(Taxon.class, "key"));
		assertNull(fixture.session.lookup(Image.class, "key"));
		fixture.session.beforeChunk((org.springframework.batch.core.scope.context.ChunkContext) null);
		assertNull(fixture.session.lookup(Taxon.class, "key"));
		fixture.verify();
	}

	@Test
	public void testResolveReferenceCreatesMissingReferenceAndCachesIt() {
		var fixture = new ImportSessionTestFixture();
		fixture.expectSource();
		expect(fixture.references.findByIdentifier("ref:1")).andReturn(Optional.empty());
		fixture.replay();
		assertNull(fixture.session.resolveReference(null));
		assertNull(fixture.session.resolveReference(" "));
		var reference = fixture.session.resolveReference("ref:1");
		assertEquals("ref:1", reference.getIdentifier());
		assertSame(fixture.source, reference.getAuthority());
		assertSame(reference, fixture.session.resolveReference("ref:1"));
		fixture.verify();
	}

	@Test
	public void testResolveReferenceReturnsPersistedReference() {
		var fixture = new ImportSessionTestFixture();
		var persisted = new Reference();
		expect(fixture.references.findByIdentifier("ref:1")).andReturn(Optional.of(persisted));
		fixture.replay();
		assertSame(persisted, fixture.session.resolveReference("ref:1"));
		fixture.verify();
	}

	@Test
	public void testResolveImageCreatesMissingImage() {
		var fixture = new ImportSessionTestFixture();
		fixture.expectSource();
		expect(fixture.images.findByIdentifier("img:1")).andReturn(Optional.empty());
		fixture.replay();
		var image = fixture.session.resolveImage("img:1");
		assertEquals("img:1", image.getIdentifier());
		assertSame(fixture.source, image.getAuthority());
		assertSame(image, fixture.session.resolveImage("img:1"));
		fixture.verify();
	}

	@Test
	public void testReplaceReferencesResolvesAndClearsOldValues() {
		var fixture = new ImportSessionTestFixture();
		fixture.expectSource();
		var old = new Reference();
		old.setIdentifier("old");
		var incomingOne = new Reference();
		incomingOne.setIdentifier("new:1");
		var incomingTwo = new Reference();
		incomingTwo.setIdentifier("new:2");
		expect(fixture.references.findByIdentifier("new:1")).andReturn(Optional.empty());
		var persisted = new Reference();
		expect(fixture.references.findByIdentifier("new:2")).andReturn(Optional.of(persisted));
		fixture.replay();
		var target = new HashSet<>(List.of(old));
		fixture.session.replaceReferences(target, List.of(incomingOne, incomingTwo));
		assertEquals(2, target.size());
		assertFalse(target.contains(old));
		assertTrue(target.stream().anyMatch(reference -> "new:1".equals(reference.getIdentifier())));
		assertTrue(target.contains(persisted));
		fixture.verify();
	}

}
