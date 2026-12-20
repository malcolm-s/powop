package org.powo.harvest.boot;

import org.springframework.batch.core.launch.support.TaskExecutorJobLauncher;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.test.JobLauncherTestUtils;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.core.task.SyncTaskExecutor;

@Configuration
@Import(HarvestTestConfiguration.class)
public class HarvestBatchTestConfiguration {

	@Bean
	public TaskExecutorJobLauncher syncJobLauncher(JobRepository jobRepository) {
		var jobLauncher = new TaskExecutorJobLauncher();
		jobLauncher.setJobRepository(jobRepository);
		jobLauncher.setTaskExecutor(new SyncTaskExecutor());
		return jobLauncher;
	}

	@Bean
	public JobLauncherTestUtils jobLauncherTestUtils(
			@Qualifier("syncJobLauncher") TaskExecutorJobLauncher jobLauncher) {
		var utils = new JobLauncherTestUtils();
		utils.setJobLauncher(jobLauncher);
		return utils;
	}
}
