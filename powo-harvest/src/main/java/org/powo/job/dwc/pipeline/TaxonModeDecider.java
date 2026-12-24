package org.powo.job.dwc.pipeline;

import org.powo.model.constants.TaxonMode;
import org.springframework.batch.core.job.JobExecution;
import org.springframework.batch.core.job.flow.FlowExecutionStatus;
import org.springframework.batch.core.job.flow.JobExecutionDecider;
import org.springframework.batch.core.step.StepExecution;

/**
 * Decides whether to import names, link taxonomy, or skip taxa.
 */
public final class TaxonModeDecider implements JobExecutionDecider {

	@Override
	public FlowExecutionStatus decide(JobExecution jobExecution, StepExecution stepExecution) {
		var mode = ProcessingMode.resolve(jobExecution, "taxon.processing.mode",
				TaxonMode.NONE.getProcessingMode());
		return new FlowExecutionStatus(mode);
	}

}
