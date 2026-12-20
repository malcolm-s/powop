package org.powo.harvest.common;

import org.powo.harvest.service.HarvestRunService;
import org.springframework.batch.core.JobExecution;
import org.springframework.batch.core.listener.JobExecutionListenerSupport;
import org.springframework.stereotype.Component;

/**
 * Tells the run service when a job finishes, so the next job in the sequence
 * can start.
 */
@Component
public class HarvestRunListener extends JobExecutionListenerSupport {

	private final HarvestRunService harvestRunService;

	public HarvestRunListener(final HarvestRunService harvestRunService) {
		this.harvestRunService = harvestRunService;
	}

	@Override
	public void afterJob(JobExecution jobExecution) {
		harvestRunService.onJobFinished();
	}
}
