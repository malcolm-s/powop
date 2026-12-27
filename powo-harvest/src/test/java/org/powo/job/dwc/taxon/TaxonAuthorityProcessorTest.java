package org.powo.job.dwc.taxon;

import static org.easymock.EasyMock.expect;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.powo.job.dwc.pipeline.ImportSessionTestFixture;
import org.powo.model.Taxon;
import org.springframework.batch.core.step.StepExecution;

public class TaxonAuthorityProcessorTest {

	private TaxonRecord record(String identifier) {
		var record = new TaxonRecord();
		record.setIdentifier(identifier);
		return record;
	}

	private void previousImport(ImportSessionTestFixture fixture, long readCount) {
		var previous = new StepExecution("importCoreFile", fixture.stepExecution.getJobExecution());
		previous.setReadCount(readCount);
		fixture.stepExecution.getJobExecution().addStepExecution(previous);
	}

	@Test
	public void testAddsAuthorityToLoadedTaxon() throws Exception {
		var fixture = new ImportSessionTestFixture();
		previousImport(fixture, 1);
		var taxon = new Taxon();
		taxon.setIdentifier("taxon:1");
		expect(fixture.taxa.findByIdentifier("taxon:1")).andReturn(Optional.of(taxon));
		fixture.expectSource();
		fixture.replay();
		var result = new TaxonAuthorityProcessor(fixture.session).process(record("taxon:1"));
		assertNull(result);
		assertTrue(taxon.getAuthorities().contains(fixture.source));
		fixture.verify();
	}

	@Test
	public void testSkipsWhenNoRowsWereImported() throws Exception {
		var fixture = new ImportSessionTestFixture();
		previousImport(fixture, 0);
		fixture.replay();
		var result = new TaxonAuthorityProcessor(fixture.session).process(record("taxon:1"));
		assertNull(result);
		fixture.verify();
	}

	@Test
	public void testSkipsMissingIdentifierAndMissingTaxon() throws Exception {
		var fixture = new ImportSessionTestFixture();
		previousImport(fixture, 1);
		expect(fixture.taxa.findByIdentifier("taxon:1")).andReturn(Optional.empty());
		fixture.replay();
		var processor = new TaxonAuthorityProcessor(fixture.session);
		assertNull(processor.process(record(null)));
		assertNull(processor.process(record("taxon:1")));
		fixture.verify();
	}

}
