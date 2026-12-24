package org.powo.job.dwc;

import java.io.File;
import java.io.IOException;

import org.apache.commons.io.FileUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.batch.core.scope.context.ChunkContext;
import org.springframework.batch.core.step.StepContribution;
import org.springframework.batch.core.step.tasklet.Tasklet;
import org.springframework.batch.infrastructure.repeat.RepeatStatus;
import org.springframework.stereotype.Component;

/**
 * Deletes the downloaded archive and unpacked files.
 */
@Component
public class DeleteHarvestFilesTasklet implements Tasklet {

	private static final Logger logger = LoggerFactory.getLogger(DeleteHarvestFilesTasklet.class);

	@Override
	public RepeatStatus execute(StepContribution contribution, ChunkContext chunkContext) throws Exception {
		var context = chunkContext.getStepContext().getStepExecution().getJobExecution().getExecutionContext();
		delete(context.getString("temporary.file.name"));
		delete(context.getString("unpack.directory.name"));
		return RepeatStatus.FINISHED;
	}

	private void delete(String path) throws IOException {
		if (path == null) {
			return;
		}
		var file = new File(path);
		if (!file.exists()) {
			logger.debug("Harvest resource {} does not exist, ignoring", path);
			return;
		}
		if (file.isDirectory()) {
			FileUtils.deleteDirectory(file);
		} else if (!file.delete()) {
			throw new IOException("The file " + file + " cannot be deleted.");
		}
	}

}
