package org.powo.job.dwc;

import org.powo.job.dwc.read.ArchiveUnpacker;
import org.springframework.batch.core.ExitStatus;
import org.springframework.batch.core.scope.context.ChunkContext;
import org.springframework.batch.core.step.StepContribution;
import org.springframework.batch.core.step.tasklet.Tasklet;
import org.springframework.batch.infrastructure.repeat.RepeatStatus;
import org.springframework.stereotype.Component;

/**
 * Unpacks the downloaded Darwin Core archive into the spool directory.
 */
@Component
public class UnpackArchiveTasklet implements Tasklet {

	private final ArchiveUnpacker archiveUnpacker;

	public UnpackArchiveTasklet(ArchiveUnpacker archiveUnpacker) {
		this.archiveUnpacker = archiveUnpacker;
	}

	@Override
	public RepeatStatus execute(StepContribution contribution, ChunkContext chunkContext) throws Exception {
		var context = chunkContext.getStepContext().getStepExecution().getJobExecution().getExecutionContext();
		var result = archiveUnpacker.unpackArchive(context.getString("temporary.file.name"),
				context.getString("unpack.directory.name"));
		if (result == null || ExitStatus.FAILED.getExitCode().equals(result.getExitCode())) {
			contribution.setExitStatus(ExitStatus.FAILED);
			throw new IllegalStateException("Could not unpack archive");
		}
		contribution.setExitStatus(result);
		return RepeatStatus.FINISHED;
	}

}
