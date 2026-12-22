package org.powo.harvest.controller.admin;

import org.powo.api.job.JobExecutionInfo;

/**
 * One row in the admin runs list.
 */
public record RunRow(JobExecutionInfo run, String started, String duration) {

	public String job() {
		return run.getJob() == null ? "" : run.getJob();
	}

	public String resource() {
		return run.getResource() == null ? "" : run.getResource();
	}

	public String status() {
		return run.getStatus() == null ? "" : run.getStatus().name();
	}

	public String exitCode() {
		return run.getExitCode() == null ? "" : run.getExitCode();
	}

	public String exitDescription() {
		return run.getExitDescription() == null ? "" : run.getExitDescription();
	}

	public boolean failed() {
		return "FAILED".equals(status()) || "FAILED".equals(exitCode());
	}

	public boolean completed() {
		return "COMPLETED".equals(status());
	}
}
