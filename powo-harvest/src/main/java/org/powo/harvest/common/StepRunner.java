package org.powo.harvest.common;

import org.springframework.batch.core.BatchStatus;
import org.springframework.batch.core.ExitStatus;
import org.springframework.batch.core.JobExecution;
import org.springframework.batch.core.JobExecutionException;
import org.springframework.batch.core.JobInterruptedException;
import org.springframework.batch.core.Step;
import org.springframework.batch.core.StepExecution;
import org.springframework.batch.core.job.SimpleStepHandler;
import org.springframework.batch.core.repository.JobRepository;

/**
 * Runs the steps of one job execution. After a step does not complete, later
 * calls to {@link #run(Step)} do nothing.
 */
public final class StepRunner {

	private final JobExecution execution;

	private final SimpleStepHandler stepHandler;

	private StepExecution lastStepExecution;

	private boolean failed;

	private String finalExitCode;

	public StepRunner(JobExecution execution, JobRepository jobRepository) {
		this.execution = execution;
		this.stepHandler = new SimpleStepHandler(jobRepository);
	}

	public StepExecution run(Step step) throws JobExecutionException {
		if (failed) {
			return lastStepExecution;
		}

		var stepExecution = stepHandler.handleStep(step, execution);
		if (stepExecution == null) {
			return null;
		}

		if (stepExecution.isTerminateOnly()) {
			throw new JobInterruptedException("Step requested termination: " + stepExecution,
					stepExecution.getStatus());
		}

		lastStepExecution = stepExecution;

		String exitCode = stepExecution.getExitStatus().getExitCode();
		boolean completed = exitCode.equals(ExitStatus.COMPLETED.getExitCode());
		if (stepExecution.getStatus() != BatchStatus.COMPLETED
				|| (!completed && !exitCode.equals("NOT_MODIFIED"))) {
			failed = true;
		}

		return stepExecution;
	}

	public void end(String exitCode) {
		if (!failed) {
			finalExitCode = exitCode;
		}
	}

	public void finish() {
		if (finalExitCode != null) {
			execution.setStatus(BatchStatus.COMPLETED);
			execution.setExitStatus(new ExitStatus(finalExitCode));
			return;
		}

		if (lastStepExecution == null) {
			execution.setStatus(BatchStatus.COMPLETED);
			execution.setExitStatus(ExitStatus.COMPLETED);
			return;
		}

		if (lastStepExecution.getStatus() == BatchStatus.COMPLETED && failed) {
			execution.setStatus(BatchStatus.FAILED);
		} else {
			execution.upgradeStatus(lastStepExecution.getStatus());
		}
		execution.setExitStatus(lastStepExecution.getExitStatus());
	}
}
