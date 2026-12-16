package org.powo.harvest.boot;

import org.springframework.batch.core.launch.support.SimpleJobLauncher;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.test.JobLauncherTestUtils;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

@Configuration
@Import(HarvestTestConfiguration.class)
public class HarvestBatchTestConfiguration {

	@Bean
	public SimpleJobLauncher syncJobLauncher(JobRepository jobRepository) {
		SimpleJobLauncher jobLauncher = new SimpleJobLauncher();
		jobLauncher.setJobRepository(jobRepository);
		return jobLauncher;
	}

	@Bean
	public JobLauncherTestUtils jobLauncherTestUtils(
			@Qualifier("syncJobLauncher") SimpleJobLauncher jobLauncher) {
		JobLauncherTestUtils utils = new JobLauncherTestUtils();
		utils.setJobLauncher(jobLauncher);
		return utils;
	}
}
