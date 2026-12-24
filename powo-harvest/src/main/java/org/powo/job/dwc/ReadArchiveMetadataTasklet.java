package org.powo.job.dwc;

import org.powo.job.dwc.read.ArchiveMetadataReader;
import org.springframework.batch.core.ExitStatus;
import org.springframework.batch.core.scope.context.ChunkContext;
import org.springframework.batch.core.step.StepContribution;
import org.springframework.batch.core.step.tasklet.Tasklet;
import org.springframework.batch.infrastructure.repeat.RepeatStatus;
import org.springframework.stereotype.Component;

/**
 * Reads archive metadata into the job execution context.
 */
@Component
public class ReadArchiveMetadataTasklet implements Tasklet {

	private final ArchiveMetadataReader archiveMetadataReader;

	public ReadArchiveMetadataTasklet(ArchiveMetadataReader archiveMetadataReader) {
		this.archiveMetadataReader = archiveMetadataReader;
	}

	@Override
	public RepeatStatus execute(StepContribution contribution, ChunkContext chunkContext) throws Exception {
		var execution = chunkContext.getStepContext().getStepExecution().getJobExecution();
		var parameters = execution.getJobParameters();
		var context = execution.getExecutionContext();
		var result = archiveMetadataReader.readMetadata(context.getString("unpack.directory.name"),
				parameters.getString("authority.name"), parameters.getString("meta.errors.fail"), context);
		if (result == null || ExitStatus.FAILED.getExitCode().equals(result.getExitCode())) {
			contribution.setExitStatus(ExitStatus.FAILED);
			throw new IllegalStateException("Could not read archive metadata");
		}
		contribution.setExitStatus(result);
		return RepeatStatus.FINISHED;
	}

}
