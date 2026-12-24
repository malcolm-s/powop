package org.powo.job.dwc.pipeline;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.springframework.batch.core.job.JobExecution;
import org.springframework.batch.core.job.JobInstance;
import org.springframework.batch.core.job.parameters.JobParametersBuilder;

public class ProcessingModeTest {

	private JobExecution jobExecution(String... parameters) {
		var builder = new JobParametersBuilder();
		for (var i = 0; i + 1 < parameters.length; i += 2) {
			builder.addString(parameters[i], parameters[i + 1]);
		}
		return new JobExecution(1L, new JobInstance(1L, "job"), builder.toJobParameters());
	}

	@Test
	public void testDefaultWhenNothingSet() {
		var execution = jobExecution();
		assertEquals("DEFAULT", ProcessingMode.resolve(execution, "mode", "DEFAULT"));
		assertTrue(ProcessingMode.isImportEnabled(execution, "mode", "IMPORT"));
	}

	@Test
	public void testJobParameterIsUsed() {
		var execution = jobExecution("mode", "IMPORT");
		assertEquals("IMPORT", ProcessingMode.resolve(execution, "mode", "DEFAULT"));
		assertTrue(ProcessingMode.isImportEnabled(execution, "mode", "IMPORT"));
		assertFalse(ProcessingMode.isImportEnabled(execution, "mode", "OTHER"));
	}

	@Test
	public void testExecutionContextOverridesJobParameter() {
		var execution = jobExecution("mode", "IMPORT");
		execution.getExecutionContext().putString("mode", "SKIP");
		assertEquals("SKIP", ProcessingMode.resolve(execution, "mode", "DEFAULT"));
		assertFalse(ProcessingMode.isImportEnabled(execution, "mode", "IMPORT"));
	}

	@Test
	public void testMetadataErrorDisablesExtension() {
		var execution = jobExecution("mode", "IMPORT");
		execution.getExecutionContext().putString("mode", "SKIP_WITH_ERROR");
		assertFalse(ProcessingMode.isImportEnabled(execution, "mode", "IMPORT"));
	}

	@Test
	public void testTaxonModeDecider() {
		var decider = new TaxonModeDecider();
		var defaultExecution = jobExecution();
		assertEquals("SKIP_TAXA", decider.decide(defaultExecution, null).getName());
		var namesExecution = jobExecution("taxon.processing.mode", "IMPORT_NAMES");
		assertEquals("IMPORT_NAMES", decider.decide(namesExecution, null).getName());
		var contextExecution = jobExecution("taxon.processing.mode", "IMPORT_NAMES");
		contextExecution.getExecutionContext().putString("taxon.processing.mode", "IMPORT_TAXONOMY");
		assertEquals("IMPORT_TAXONOMY", decider.decide(contextExecution, null).getName());
	}

}
