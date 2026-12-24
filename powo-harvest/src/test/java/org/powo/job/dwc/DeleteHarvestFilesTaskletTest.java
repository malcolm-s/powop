package org.powo.job.dwc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.batch.core.job.JobExecution;
import org.springframework.batch.core.job.JobInstance;
import org.springframework.batch.core.job.parameters.JobParameters;
import org.springframework.batch.core.scope.context.ChunkContext;
import org.springframework.batch.core.scope.context.StepContext;
import org.springframework.batch.core.step.StepContribution;
import org.springframework.batch.core.step.StepExecution;
import org.springframework.batch.infrastructure.repeat.RepeatStatus;

public class DeleteHarvestFilesTaskletTest {

	private ChunkContext chunkContext(JobExecution execution) {
		var stepExecution = new StepExecution("cleanup", execution);
		return new ChunkContext(new StepContext(stepExecution));
	}

	@Test
	public void testDeletesFileAndDirectory(@TempDir java.nio.file.Path directory) throws Exception {
		var temporaryFile = directory.resolve("archive.zip");
		Files.writeString(temporaryFile, "archive");
		var unpackDirectory = directory.resolve("unpacked");
		Files.createDirectories(unpackDirectory);
		Files.writeString(unpackDirectory.resolve("data.txt"), "data");
		var execution = new JobExecution(1L, new JobInstance(1L, "job"), new JobParameters());
		execution.getExecutionContext().putString("temporary.file.name", temporaryFile.toString());
		execution.getExecutionContext().putString("unpack.directory.name", unpackDirectory.toString());
		var context = chunkContext(execution);
		var contribution = new StepContribution(context.getStepContext().getStepExecution());
		var result = new DeleteHarvestFilesTasklet().execute(contribution, context);
		assertEquals(RepeatStatus.FINISHED, result);
		assertFalse(Files.exists(temporaryFile));
		assertFalse(Files.exists(unpackDirectory));
	}

	@Test
	public void testIgnoresMissingPaths(@TempDir java.nio.file.Path directory) throws Exception {
		var execution = new JobExecution(1L, new JobInstance(1L, "job"), new JobParameters());
		execution.getExecutionContext().putString("temporary.file.name",
				directory.resolve("missing.zip").toString());
		execution.getExecutionContext().putString("unpack.directory.name",
				directory.resolve("missing-dir").toString());
		var context = chunkContext(execution);
		var contribution = new StepContribution(context.getStepContext().getStepExecution());
		var result = new DeleteHarvestFilesTasklet().execute(contribution, context);
		assertEquals(RepeatStatus.FINISHED, result);
		assertTrue(Files.exists(directory));
	}

}
