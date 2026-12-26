package org.powo.job.dwc.taxon;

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
import org.powo.job.dwc.pipeline.ImportSessionTestFixture;
import org.powo.model.Taxon;
import org.powo.model.constants.TaxonomicStatus;

public class TaxonLinkingProcessorTest {

	private Taxon taxonWithIdentifier(String identifier) {
		var taxon = new Taxon();
		taxon.setIdentifier(identifier);
		return taxon;
	}

	private TaxonRecord recordWithIdentifier(String identifier) {
		var record = new TaxonRecord();
		record.setIdentifier(identifier);
		return record;
	}

	@Test
	public void testLinksRelatedTaxaAndCopiesFields() throws Exception {
		var fixture = new ImportSessionTestFixture();
		var persisted = taxonWithIdentifier("taxon:1");
		var parent = taxonWithIdentifier("parent");
		var accepted = taxonWithIdentifier("accepted");
		var original = taxonWithIdentifier("original");
		var incoming = recordWithIdentifier("taxon:1");
		incoming.setParentNameUsageIdentifier("parent");
		incoming.setAcceptedNameUsageIdentifier("accepted");
		incoming.setOriginalNameUsageIdentifier("original");
		incoming.setTaxonomicStatus(TaxonomicStatus.Accepted);
		incoming.setClazz("Liliopsida");
		incoming.setBibliographicCitation("citation");
		incoming.getCommonFields().setCreated(new DateTime(1000));
		incoming.getCommonFields().setModified(new DateTime(2000));
		expect(fixture.taxa.findByIdentifierNoFlush("taxon:1")).andReturn(Optional.of(persisted));
		expect(fixture.taxa.findByIdentifierNoFlush("parent")).andReturn(Optional.of(parent));
		expect(fixture.taxa.findByIdentifierNoFlush("accepted")).andReturn(Optional.of(accepted));
		expect(fixture.taxa.findByIdentifierNoFlush("original")).andReturn(Optional.of(original));
		fixture.expectSource();
		fixture.replay();
		var result = new TaxonLinkingProcessor(fixture.session).process(incoming);
		assertSame(persisted, result);
		assertSame(parent, persisted.getParentNameUsage());
		assertSame(accepted, persisted.getAcceptedNameUsage());
		assertSame(original, persisted.getOriginalNameUsage());
		assertEquals(TaxonomicStatus.Accepted, persisted.getTaxonomicStatus());
		assertEquals("Liliopsida", persisted.getClazz());
		assertEquals("citation", persisted.getBibliographicCitation());
		assertEquals(new DateTime(1000), persisted.getCreated());
		assertEquals(new DateTime(2000), persisted.getModified());
		assertSame(fixture.source, persisted.getAuthority());
		assertTrue(persisted.getAuthorities().contains(fixture.source));
		fixture.verify();
	}

	@Test
	public void testMissingLinksAreCleared() throws Exception {
		var fixture = new ImportSessionTestFixture();
		var persisted = taxonWithIdentifier("taxon:1");
		persisted.setParentNameUsage(taxonWithIdentifier("old-parent"));
		persisted.setAcceptedNameUsage(taxonWithIdentifier("old-accepted"));
		persisted.setOriginalNameUsage(taxonWithIdentifier("old-original"));
		var incoming = recordWithIdentifier("taxon:1");
		expect(fixture.taxa.findByIdentifierNoFlush("taxon:1")).andReturn(Optional.of(persisted));
		fixture.expectSource();
		fixture.replay();
		new TaxonLinkingProcessor(fixture.session).process(incoming);
		assertNull(persisted.getParentNameUsage());
		assertNull(persisted.getAcceptedNameUsage());
		assertNull(persisted.getOriginalNameUsage());
		fixture.verify();
	}

	@Test
	public void testUnknownRelatedTaxonBecomesNull() throws Exception {
		var fixture = new ImportSessionTestFixture();
		var persisted = taxonWithIdentifier("taxon:1");
		var incoming = recordWithIdentifier("taxon:1");
		incoming.setParentNameUsageIdentifier("missing");
		expect(fixture.taxa.findByIdentifierNoFlush("taxon:1")).andReturn(Optional.of(persisted));
		expect(fixture.taxa.findByIdentifierNoFlush("missing")).andReturn(Optional.empty());
		fixture.expectSource();
		fixture.replay();
		new TaxonLinkingProcessor(fixture.session).process(incoming);
		assertNull(persisted.getParentNameUsage());
		fixture.verify();
	}

	@Test
	public void testMissingIdentifierThrows() {
		var fixture = new ImportSessionTestFixture();
		fixture.replay();
		var processor = new TaxonLinkingProcessor(fixture.session);
		assertThrows(DarwinCoreProcessingException.class, () -> processor.process(new TaxonRecord()));
		var empty = new TaxonRecord();
		empty.setIdentifier("");
		assertThrows(DarwinCoreProcessingException.class, () -> processor.process(empty));
		fixture.verify();
	}

	@Test
	public void testMissingPersistedTaxonThrows() {
		var fixture = new ImportSessionTestFixture();
		expect(fixture.taxa.findByIdentifierNoFlush("taxon:1")).andReturn(Optional.empty());
		fixture.replay();
		var processor = new TaxonLinkingProcessor(fixture.session);
		assertThrows(DarwinCoreProcessingException.class,
				() -> processor.process(recordWithIdentifier("taxon:1")));
		fixture.verify();
	}

}
