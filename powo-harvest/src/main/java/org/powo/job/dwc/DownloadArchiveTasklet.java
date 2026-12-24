package org.powo.job.dwc;

import org.powo.harvest.common.GetResourceClient;
import org.springframework.batch.core.ExitStatus;
import org.springframework.batch.core.scope.context.ChunkContext;
import org.springframework.batch.core.step.StepContribution;
import org.springframework.batch.core.step.tasklet.Tasklet;
import org.springframework.batch.infrastructure.repeat.RepeatStatus;
import org.springframework.stereotype.Component;

/**
 * Downloads the Darwin Core archive to the temporary file.
 */
@Component
public class DownloadArchiveTasklet implements Tasklet {

	private final GetResourceClient getResourceClient;

	public DownloadArchiveTasklet(GetResourceClient getResourceClient) {
		this.getResourceClient = getResourceClient;
	}

	@Override
	public RepeatStatus execute(StepContribution contribution, ChunkContext chunkContext) throws Exception {
		var execution = chunkContext.getStepContext().getStepExecution().getJobExecution();
		var parameters = execution.getJobParameters();
		var context = execution.getExecutionContext();
		var result = getResourceClient.getBinaryResource(parameters.getString("authority.uri"),
				context.getString("temporary.file.name"), parameters.getString("authority.last.harvested"));
		if (result == null || ExitStatus.FAILED.getExitCode().equals(result.getExitCode())) {
			contribution.setExitStatus(ExitStatus.FAILED);
			throw new IllegalStateException("Could not download archive " + parameters.getString("authority.uri"));
		}
		contribution.setExitStatus(result);
		return RepeatStatus.FINISHED;
	}

}
