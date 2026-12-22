package org.powo.harvest.common;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.Date;

import org.junit.jupiter.api.Test;
import org.springframework.batch.core.job.JobExecution;
import org.springframework.batch.core.job.JobInstance;
import org.springframework.batch.core.job.parameters.JobParameters;
import org.springframework.batch.core.job.parameters.JobParametersBuilder;
import org.springframework.batch.core.step.StepExecution;
import org.springframework.batch.infrastructure.item.ExecutionContext;

public class DefaultJobParametersExtractorTest {

	@Test
	public void extractsValuesFromContextsAndParentParameters() {
		var parameters = new JobParametersBuilder()
				.addString("shared", "fromParent")
				.addString("jobParamOnly", "jobValue")
				.toJobParameters();
		var jobContext = new ExecutionContext();
		jobContext.putString("plain", "fromJobContext");
		jobContext.putString("bothContext", "fromJobContext");
		var stepContext = new ExecutionContext();
		stepContext.putString("plain", "fromStepContext");
		stepContext.putString("bothContext", "fromStepContext");
		stepContext.putString("stepOnly", "stepValue");
		var extractor = new DefaultJobParametersExtractor();
		extractor.setKeys(new String[] { "plain", "bothContext", "stepOnly", "jobParamOnly", "missing" });

		var result = extractor.getJobParameters(null, stepWith(parameters, jobContext, stepContext));

		assertEquals("fromParent", result.getString("shared"), "Parent parameters should be copied");
		assertEquals("fromStepContext", result.getString("plain"), "Step context should override job context");
		assertEquals("fromStepContext", result.getString("bothContext"), "Step context should win");
		assertEquals("stepValue", result.getString("stepOnly"), "Step context value should be extracted");
		assertEquals("jobValue", result.getString("jobParamOnly"), "Job parameter should be extracted");
		assertNull(result.getParameter("missing"), "Missing key should not create a parameter");
	}

	@Test
	public void extractsTypedValuesFromContextsAndParameters() {
		var created = new Date(1_000_000L);
		var stepDate = new Date(2_000_000L);
		var paramDate = new Date(3_000_000L);
		var parameters = new JobParametersBuilder()
				.addLong("paramCount", 9L)
				.addLong("paramInt", 10L)
				.addDouble("paramRatio", 3.5)
				.addString("paramName", "jobParam")
				.addDate("paramDate", paramDate)
				.toJobParameters();
		var jobContext = new ExecutionContext();
		jobContext.putLong("count", 5L);
		jobContext.putInt("intValue", 6);
		jobContext.putDouble("ratio", 1.25);
		jobContext.putString("name", "jobContext");
		jobContext.put("created", created);
		jobContext.put("values", new String[] { "a", "b" });
		var stepContext = new ExecutionContext();
		stepContext.putLong("stepCount", 7L);
		stepContext.putInt("stepInt", 8);
		stepContext.putDouble("stepRatio", 2.5);
		stepContext.putString("stepName", "stepContext");
		stepContext.put("stepDate", stepDate);
		stepContext.put("stepValues", new String[] { "c" });
		var extractor = new DefaultJobParametersExtractor();
		extractor.setKeys(new String[] {
				"count(long)", "stepCount(long)", "paramCount(long)",
				"intValue(int)", "stepInt(int)", "paramInt(int)",
				"ratio(double)", "stepRatio(double)", "paramRatio(double)",
				"name(string)", "stepName(string)", "paramName(string)",
				"created(date)", "stepDate(date)", "paramDate(date)",
				"values(array)", "stepValues(array)"
		});

		var result = extractor.getJobParameters(null, stepWith(parameters, jobContext, stepContext));

		assertEquals(5L, result.getParameter("count").value(), "Long job context value should be extracted");
		assertEquals(7L, result.getParameter("stepCount").value(), "Long step context value should be extracted");
		assertEquals(9L, result.getParameter("paramCount").value(), "Long job parameter should be extracted");
		assertEquals(6L, result.getParameter("intValue").value(), "Int job context value should be extracted");
		assertEquals(8L, result.getParameter("stepInt").value(), "Int step context value should be extracted");
		assertEquals(10L, result.getParameter("paramInt").value(), "Int job parameter should be extracted");
		assertEquals(1.25, result.getParameter("ratio").value(), "Double job context value should be extracted");
		assertEquals(2.5, result.getParameter("stepRatio").value(), "Double step context value should be extracted");
		assertEquals(3.5, result.getParameter("paramRatio").value(), "Double job parameter should be extracted");
		assertEquals("jobContext", result.getString("name"), "String job context value should be extracted");
		assertEquals("stepContext", result.getString("stepName"), "String step context value should be extracted");
		assertEquals("jobParam", result.getString("paramName"), "String job parameter should be extracted");
		assertEquals(created, result.getParameter("created").value(), "Date job context value should be extracted");
		assertEquals(stepDate, result.getParameter("stepDate").value(), "Date step context value should be extracted");
		assertEquals(paramDate, result.getParameter("paramDate").value(), "Date job parameter should be extracted");
		assertEquals("[a, b]", result.getString("values"), "Array job context value should be joined");
		assertEquals("[c]", result.getString("stepValues"), "Array step context value should be joined");
	}

	private static StepExecution stepWith(JobParameters parameters, ExecutionContext jobContext,
			ExecutionContext stepContext) {
		var jobExecution = new JobExecution(1L, new JobInstance(1L, "testJob"), parameters);
		jobExecution.setExecutionContext(jobContext);
		var stepExecution = new StepExecution("testStep", jobExecution);
		stepExecution.setExecutionContext(stepContext);
		return stepExecution;
	}
}
