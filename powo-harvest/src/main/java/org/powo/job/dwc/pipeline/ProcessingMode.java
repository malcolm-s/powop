package org.powo.job.dwc.pipeline;

import org.springframework.batch.core.job.JobExecution;

/**
 * Resolves processing modes from metadata and job parameters.
 */
public final class ProcessingMode {

	private ProcessingMode() {
	}

	public static String resolve(JobExecution jobExecution, String key, String defaultMode) {
		var executionContext = jobExecution.getExecutionContext();
		if (executionContext.containsKey(key)) {
			return executionContext.getString(key);
		}
		var parameters = jobExecution.getJobParameters();
		if (parameters != null && parameters.getParameter(key) != null) {
			return parameters.getString(key);
		}
		return defaultMode;
	}

	public static boolean isImportEnabled(JobExecution jobExecution, String key, String importMode) {
		return importMode.equals(resolve(jobExecution, key, importMode));
	}

}
