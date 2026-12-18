package org.powo.harvest.boot;

import java.util.concurrent.ThreadPoolExecutor;

import javax.sql.DataSource;

import org.powo.harvest.jobconfig.CalculateDerivedPropertiesJobConfiguration;
import org.powo.harvest.jobconfig.DarwinCoreArchiveCreatorJobConfiguration;
import org.powo.harvest.jobconfig.DarwinCoreArchiveHarvestingJobConfiguration;
import org.powo.harvest.jobconfig.FlatFileCreatorJobConfiguration;
import org.powo.harvest.jobconfig.ReindexJobConfiguration;
import org.springframework.batch.core.configuration.JobRegistry;
import org.springframework.batch.core.configuration.annotation.JobBuilderFactory;
import org.springframework.batch.core.configuration.annotation.StepBuilderFactory;
import org.springframework.batch.core.configuration.support.AutomaticJobRegistrar;
import org.springframework.batch.core.configuration.support.DefaultJobLoader;
import org.springframework.batch.core.configuration.support.GenericApplicationContextFactory;
import org.springframework.batch.core.configuration.support.MapJobRegistry;
import org.springframework.batch.core.explore.support.JobExplorerFactoryBean;
import org.springframework.batch.core.launch.support.SimpleJobLauncher;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.repository.support.JobRepositoryFactoryBean;
import org.springframework.batch.core.scope.StepScope;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.task.TaskExecutor;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.transaction.PlatformTransactionManager;

@Configuration
public class HarvestBatchConfiguration {

	@Bean
	public static StepScope stepScope() {
		var stepScope = new StepScope();
		stepScope.setAutoProxy(false);
		return stepScope;
	}

	@Bean
	public SimpleJobLauncher asynchronousJobLauncher(
			JobRepository jobRepository,
			@Qualifier("poolTaskExecutor") TaskExecutor taskExecutor) {
		var jobLauncher = new SimpleJobLauncher();
		jobLauncher.setJobRepository(jobRepository);
		jobLauncher.setTaskExecutor(taskExecutor);
		return jobLauncher;
	}

	@Bean(name = "poolTaskExecutor")
	public ThreadPoolTaskExecutor poolTaskExecutor() {
		var executor = new ThreadPoolTaskExecutor();
		executor.setCorePoolSize(8);
		executor.setMaxPoolSize(8);
		executor.setQueueCapacity(Integer.MAX_VALUE);
		executor.setRejectedExecutionHandler(new ThreadPoolExecutor.CallerRunsPolicy());
		return executor;
	}

	@Bean
	public JobRepositoryFactoryBean jobRepository(
			DataSource dataSource,
			PlatformTransactionManager transactionManager) {
		var jobRepository = new JobRepositoryFactoryBean();
		jobRepository.setDataSource(dataSource);
		jobRepository.setTransactionManager(transactionManager);
		jobRepository.setDatabaseType("MySQL");
		return jobRepository;
	}

	@Bean
	public JobExplorerFactoryBean jobExplorer(DataSource dataSource) {
		var jobExplorer = new JobExplorerFactoryBean();
		jobExplorer.setDataSource(dataSource);
		return jobExplorer;
	}

	@Bean
	public MapJobRegistry jobRegistry() {
		return new MapJobRegistry();
	}

	@Bean
	public AutomaticJobRegistrar jobLoader(ApplicationContext applicationContext, JobRegistry jobRegistry) {
		var factories = new GenericApplicationContextFactory[] {
				new GenericApplicationContextFactory(ReindexJobConfiguration.class),
				new GenericApplicationContextFactory(FlatFileCreatorJobConfiguration.class),
				new GenericApplicationContextFactory(DarwinCoreArchiveHarvestingJobConfiguration.class),
				new GenericApplicationContextFactory(DarwinCoreArchiveCreatorJobConfiguration.class),
				new GenericApplicationContextFactory(CalculateDerivedPropertiesJobConfiguration.class)
		};
		for (var factory : factories) {
			factory.setApplicationContext(applicationContext);
		}

		var defaultJobLoader = new DefaultJobLoader();
		defaultJobLoader.setJobRegistry(jobRegistry);

		var jobLoader = new AutomaticJobRegistrar();
		jobLoader.setApplicationContextFactories(factories);
		jobLoader.setJobLoader(defaultJobLoader);
		return jobLoader;
	}

	@Bean
	public JobBuilderFactory jobBuilderFactory(JobRepository jobRepository) {
		return new JobBuilderFactory(jobRepository);
	}

	@Bean
	public StepBuilderFactory stepBuilderFactory(
			JobRepository jobRepository,
			PlatformTransactionManager transactionManager) {
		return new StepBuilderFactory(jobRepository, transactionManager);
	}
}
