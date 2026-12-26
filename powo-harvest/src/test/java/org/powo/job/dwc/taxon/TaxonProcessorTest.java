package org.powo.job.dwc.taxon;

import static org.easymock.EasyMock.expect;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;

import org.joda.time.DateTime;
import org.junit.jupiter.api.Test;
import org.powo.job.dwc.exception.DarwinCoreProcessingException;
import org.powo.job.dwc.pipeline.ImportSessionTestFixture;
import org.powo.model.Taxon;

public class TaxonProcessorTest {

	@Test
	public void testCreatesNewTaxon() throws Exception {
		var fixture = new ImportSessionTestFixture();
		var record = new TaxonRecord();
		record.setIdentifier("taxon:1");
		record.setScientificName("Aa");
		record.setParentNameUsageIdentifier("ignored-parent");
		record.setAcceptedNameUsageIdentifier("ignored-accepted");
		record.setOriginalNameUsageIdentifier("ignored-original");
		fixture.expectSource();
		expect(fixture.taxa.findByIdentifier("taxon:1")).andReturn(Optional.empty());
		fixture.replay();
		var processor = new TaxonProcessor(fixture.session);
		var result = processor.process(record);
		assertNotSame(record, result);
		assertSame(fixture.source, result.getAuthority());
		assertTrue(result.getAuthorities().contains(fixture.source));
		assertNull(result.getParentNameUsage());
		assertNull(result.getAcceptedNameUsage());
		assertNull(result.getOriginalNameUsage());
		assertEquals("Aa", result.getScientificName());
		assertEquals("taxon:1", result.getIdentifier());
		fixture.verify();
	}

	@Test
	public void testCreatesNewTaxonWithResource() throws Exception {
		var fixture = new ImportSessionTestFixture("resource.identifier", "resource:1");
		var resource = fixture.resource("resource:1");
		var record = new TaxonRecord();
		record.setIdentifier("taxon:1");
		fixture.expectSource();
		expect(fixture.taxa.findByIdentifier("taxon:1")).andReturn(Optional.empty());
		expect(fixture.resources.findByIdentifier("resource:1")).andReturn(Optional.of(resource));
		fixture.replay();
		var result = new TaxonProcessor(fixture.session).process(record);
		assertSame(resource, result.getResource());
		fixture.verify();
	}

	@Test
	public void testUpdatesChangedTaxon() throws Exception {
		var fixture = new ImportSessionTestFixture();
		var persisted = new Taxon();
		persisted.setIdentifier("taxon:1");
		persisted.setScientificName("Old name");
		persisted.setModified(new DateTime(1000));
		persisted.setAuthority(fixture.source);
		var record = new TaxonRecord();
		record.setIdentifier("taxon:1");
		record.setScientificName("New name");
		record.setFamily("Araceae");
		record.getCommonFields().setModified(new DateTime(2000));
		fixture.expectSource();
		expect(fixture.taxa.findByIdentifier("taxon:1")).andReturn(Optional.of(persisted));
		fixture.replay();
		var result = new TaxonProcessor(fixture.session).process(record);
		assertSame(persisted, result);
		assertEquals("New name", persisted.getScientificName());
		assertEquals("Araceae", persisted.getFamily());
		assertEquals(new DateTime(2000), persisted.getModified());
		assertTrue(persisted.getAuthorities().contains(fixture.source));
		fixture.verify();
	}

	@Test
	public void testSkipsUnmodifiedTaxon() throws Exception {
		var fixture = new ImportSessionTestFixture();
		var persisted = new Taxon();
		persisted.setIdentifier("taxon:1");
		persisted.setScientificName("Old name");
		persisted.setModified(new DateTime(2000));
		persisted.setAuthority(fixture.source);
		var record = new TaxonRecord();
		record.setIdentifier("taxon:1");
		record.setScientificName("New name");
		record.getCommonFields().setModified(new DateTime(1000));
		fixture.expectSource();
		expect(fixture.taxa.findByIdentifier("taxon:1")).andReturn(Optional.of(persisted));
		fixture.replay();
		var result = new TaxonProcessor(fixture.session).process(record);
		assertSame(persisted, result);
		assertEquals("Old name", persisted.getScientificName());
		fixture.verify();
	}

	@Test
	public void testUpdatesUnmodifiedTaxonWhenSkipDisabled() throws Exception {
		var fixture = new ImportSessionTestFixture("skip.unmodified", "false");
		var persisted = new Taxon();
		persisted.setIdentifier("taxon:1");
		persisted.setScientificName("Old name");
		persisted.setModified(new DateTime(2000));
		persisted.setAuthority(fixture.source);
		var record = new TaxonRecord();
		record.setIdentifier("taxon:1");
		record.setScientificName("New name");
		record.getCommonFields().setModified(new DateTime(1000));
		fixture.expectSource();
		expect(fixture.taxa.findByIdentifier("taxon:1")).andReturn(Optional.of(persisted));
		fixture.replay();
		new TaxonProcessor(fixture.session).process(record);
		assertEquals("New name", persisted.getScientificName());
		fixture.verify();
	}

	@Test
	public void testMissingIdentifierThrows() {
		var fixture = new ImportSessionTestFixture();
		fixture.replay();
		var processor = new TaxonProcessor(fixture.session);
		assertThrows(DarwinCoreProcessingException.class, () -> processor.process(new TaxonRecord()));
		fixture.verify();
	}

	@Test
	public void testWrongAuthorityThrows() {
		var fixture = new ImportSessionTestFixture();
		var persisted = new Taxon();
		persisted.setIdentifier("taxon:1");
		persisted.setAuthority(fixture.otherOrganisation("other"));
		var record = new TaxonRecord();
		record.setIdentifier("taxon:1");
		fixture.expectSource();
		expect(fixture.taxa.findByIdentifier("taxon:1")).andReturn(Optional.of(persisted));
		fixture.replay();
		var processor = new TaxonProcessor(fixture.session);
		assertThrows(DarwinCoreProcessingException.class, () -> processor.process(record));
		fixture.verify();
	}

}
