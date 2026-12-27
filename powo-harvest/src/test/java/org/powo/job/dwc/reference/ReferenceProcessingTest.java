package org.powo.job.dwc.reference;

import static org.easymock.EasyMock.expect;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;

import org.joda.time.DateTime;
import org.junit.jupiter.api.Test;
import org.powo.job.dwc.exception.DarwinCoreProcessingException;
import org.powo.job.dwc.pipeline.ImportContextTestFixture;
import org.powo.model.Reference;
import org.powo.model.Taxon;
import org.powo.model.constants.ReferenceType;

public class ReferenceProcessingTest {

	private ReferenceRecord reference(String identifier, String taxonIdentifier) {
		var record = new ReferenceRecord();
		record.setIdentifier(identifier);
		record.setBibliographicCitation("A citation");
		record.getTaxonIdentifiers().add(taxonIdentifier);
		return record;
	}

	private Taxon taxon(String identifier) {
		var taxon = new Taxon();
		taxon.setIdentifier(identifier);
		return taxon;
	}

	private ReferenceProcessor processor(ImportContextTestFixture fixture) {
		return new ReferenceProcessor(fixture.context, fixture.references);
	}

	@Test
	public void testCreatesReferenceAndLinksTaxon() throws Exception {
		var fixture = new ImportContextTestFixture();
		var taxon = taxon("taxon:1");
		var record = reference("ref:1", "taxon:1");
		expect(fixture.taxa.findByIdentifier("taxon:1")).andReturn(Optional.of(taxon));
		fixture.expectSource();
		expect(fixture.references.findByIdentifier("ref:1")).andReturn(Optional.empty());
		fixture.replay();
		var result = processor(fixture).process(record);
		assertEquals("ref:1", result.getIdentifier());
		assertSame(fixture.source, result.getAuthority());
		assertTrue(result.getTaxa().contains(taxon));
		assertSame(result, fixture.context.lookup(ReferenceRecord.class, "ref:1"));
		assertSame(result, fixture.context.lookup(ReferenceRecord.class, "A citation"));
		fixture.verify();
	}

	@Test
	public void testCreateCopiesAllFields() throws Exception {
		var fixture = new ImportContextTestFixture();
		var taxon = taxon("taxon:1");
		var record = reference("ref:1", "taxon:1");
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
		expect(fixture.taxa.findByIdentifier("taxon:1")).andReturn(Optional.of(taxon));
		fixture.expectSource();
		expect(fixture.references.findByIdentifier("ref:1")).andReturn(Optional.empty());
		fixture.replay();
		var result = processor(fixture).process(record);
		assertEquals("ref:1", result.getIdentifier());
		assertEquals("A citation", result.getBibliographicCitation());
		assertEquals("Creator", result.getCreator());
		assertEquals("2000", result.getDate());
		assertEquals("Description", result.getDescription());
		assertEquals(java.util.Locale.ENGLISH, result.getLanguage());
		assertEquals("Source", result.getSource());
		assertEquals("Subject", result.getSubject());
		assertEquals("Remarks", result.getTaxonRemarks());
		assertEquals("Title", result.getTitle());
		assertEquals(ReferenceType.publication, result.getType());
		assertEquals("http://example.com", result.getUri());
		assertTrue(result.getTaxa().contains(taxon));
		fixture.verify();
	}

	@Test
	public void testUpdatesExistingReferenceAndLinksTaxon() throws Exception {
		var fixture = new ImportContextTestFixture();
		var taxon = taxon("taxon:1");
		var persisted = new Reference();
		persisted.setId(42L);
		persisted.setIdentifier("ref:1");
		persisted.setAuthority(fixture.source);
		persisted.setTitle("Old title");
		persisted.setModified(new DateTime(1000));
		var incoming = reference("ref:1", "taxon:1");
		incoming.setTitle("New title");
		incoming.getCommonFields().setModified(new DateTime(2000));
		expect(fixture.taxa.findByIdentifier("taxon:1")).andReturn(Optional.of(taxon));
		fixture.expectSource();
		expect(fixture.references.findByIdentifier("ref:1")).andReturn(Optional.of(persisted));
		expect(fixture.references.linkTaxon("ref:1", "taxon:1")).andReturn(1);
		fixture.replay();
		var result = processor(fixture).process(incoming);
		assertSame(persisted, result);
		assertEquals("New title", persisted.getTitle());
		assertTrue(persisted.getTaxa().isEmpty());
		fixture.verify();
	}

	@Test
	public void testUnmodifiedReferenceStillLinksTaxon() throws Exception {
		var fixture = new ImportContextTestFixture();
		var taxon = taxon("taxon:1");
		var persisted = new Reference();
		persisted.setId(42L);
		persisted.setIdentifier("ref:1");
		persisted.setAuthority(fixture.source);
		persisted.setTitle("Old title");
		persisted.setModified(new DateTime(2000));
		var incoming = reference("ref:1", "taxon:1");
		incoming.setTitle("New title");
		incoming.getCommonFields().setModified(new DateTime(1000));
		expect(fixture.taxa.findByIdentifier("taxon:1")).andReturn(Optional.of(taxon));
		fixture.expectSource();
		expect(fixture.references.findByIdentifier("ref:1")).andReturn(Optional.of(persisted));
		expect(fixture.references.linkTaxon("ref:1", "taxon:1")).andReturn(1);
		fixture.replay();
		var result = processor(fixture).process(incoming);
		assertSame(persisted, result);
		assertEquals("Old title", persisted.getTitle());
		assertTrue(persisted.getTaxa().isEmpty());
		fixture.verify();
	}

	@Test
	public void testBoundNewReferenceAddsAnotherTaxon() throws Exception {
		var fixture = new ImportContextTestFixture();
		var firstTaxon = taxon("taxon:1");
		var secondTaxon = taxon("taxon:2");
		var first = reference("ref:1", "taxon:1");
		var second = reference("ref:1", "taxon:2");
		expect(fixture.taxa.findByIdentifier("taxon:1")).andReturn(Optional.of(firstTaxon));
		expect(fixture.taxa.findByIdentifier("taxon:2")).andReturn(Optional.of(secondTaxon));
		fixture.expectSource();
		expect(fixture.references.findByIdentifier("ref:1")).andReturn(Optional.empty());
		fixture.replay();
		var processor = processor(fixture);
		var created = processor.process(first);
		assertNull(processor.process(second));
		assertTrue(created.getTaxa().contains(firstTaxon));
		assertTrue(created.getTaxa().contains(secondTaxon));
		fixture.verify();
	}

	@Test
	public void testBoundPersistedReferenceInsertsAnotherLink() throws Exception {
		var fixture = new ImportContextTestFixture();
		var firstTaxon = taxon("taxon:1");
		var secondTaxon = taxon("taxon:2");
		var persisted = new Reference();
		persisted.setId(42L);
		persisted.setIdentifier("ref:1");
		persisted.setAuthority(fixture.source);
		persisted.setModified(new DateTime(2000));
		expect(fixture.taxa.findByIdentifier("taxon:1")).andReturn(Optional.of(firstTaxon));
		expect(fixture.taxa.findByIdentifier("taxon:2")).andReturn(Optional.of(secondTaxon));
		fixture.expectSource();
		expect(fixture.references.findByIdentifier("ref:1")).andReturn(Optional.of(persisted));
		expect(fixture.references.linkTaxon("ref:1", "taxon:1")).andReturn(1);
		expect(fixture.references.linkTaxon("ref:1", "taxon:2")).andReturn(1);
		fixture.replay();
		var processor = processor(fixture);
		var incoming = reference("ref:1", "taxon:1");
		incoming.getCommonFields().setModified(new DateTime(1000));
		assertSame(persisted, processor.process(incoming));
		assertNull(processor.process(reference("ref:1", "taxon:2")));
		assertTrue(persisted.getTaxa().isEmpty());
		fixture.verify();
	}

	@Test
	public void testMissingTaxonThrows() {
		var fixture = new ImportContextTestFixture();
		expect(fixture.taxa.findByIdentifier("taxon:1")).andReturn(Optional.empty());
		fixture.replay();
		var processor = processor(fixture);
		assertThrows(DarwinCoreProcessingException.class,
				() -> processor.process(reference("ref:1", "taxon:1")));
		fixture.verify();
	}

	@Test
	public void testWrongAuthorityThrowsBeforeLink() {
		var fixture = new ImportContextTestFixture();
		var persisted = new Reference();
		persisted.setId(42L);
		persisted.setIdentifier("ref:1");
		persisted.setAuthority(fixture.otherOrganisation("other"));
		expect(fixture.taxa.findByIdentifier("taxon:1")).andReturn(Optional.of(taxon("taxon:1")));
		fixture.expectSource();
		expect(fixture.references.findByIdentifier("ref:1")).andReturn(Optional.of(persisted));
		fixture.replay();
		var processor = processor(fixture);
		assertThrows(DarwinCoreProcessingException.class,
				() -> processor.process(reference("ref:1", "taxon:1")));
		fixture.verify();
	}

}
