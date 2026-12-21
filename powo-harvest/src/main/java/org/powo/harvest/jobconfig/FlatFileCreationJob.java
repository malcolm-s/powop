package org.powo.harvest.jobconfig;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;

import org.powo.harvest.common.StepRunner;
import org.springframework.batch.core.job.JobExecution;
import org.springframework.batch.core.job.JobExecutionException;
import org.springframework.batch.core.step.Step;
import org.springframework.batch.core.job.AbstractJob;

public class FlatFileCreationJob extends AbstractJob {

	private final Map<String, Step> steps = new LinkedHashMap<>();

	private final Step createCoreFile;

	public FlatFileCreationJob(Step createCoreFile) {
		super("FlatFileCreation");
		this.createCoreFile = createCoreFile;
		steps.put(createCoreFile.getName(), createCoreFile);
	}

	@Override
	public Step getStep(String stepName) {
		return steps.get(stepName);
	}

	@Override
	public Collection<String> getStepNames() {
		return steps.keySet();
	}

	@Override
	protected void doExecute(JobExecution execution) throws JobExecutionException {
		var format = execution.getJobParameters().getString("download.format");
		if (!"taxon".equals(format)) {
			throw new JobExecutionException("Unsupported download format: " + format);
		}

		var runner = new StepRunner(execution, getJobRepository());
		try {
			runner.run(createCoreFile);
		} finally {
			runner.finish();
		}
	}
}
