package org.powo.harvest.boot;

import java.util.concurrent.ThreadPoolExecutor;

import javax.sql.DataSource;

import org.powo.harvest.common.BOMIgnoringBufferedReaderFactory;
import org.powo.harvest.common.ChunkPerformanceLoggingListener;
import org.powo.harvest.jobconfig.CalculateDerivedPropertiesJobConfiguration;
import org.powo.harvest.jobconfig.DarwinCoreArchiveCreatorJobConfiguration;
import org.powo.harvest.jobconfig.DarwinCoreArchiveHarvestingJobConfiguration;
import org.powo.harvest.jobconfig.FlatFileCreatorJobConfiguration;
import org.powo.harvest.jobconfig.ReindexJobConfiguration;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.configuration.JobRegistry;
import org.springframework.batch.core.configuration.annotation.JobBuilderFactory;
import org.springframework.batch.core.configuration.annotation.StepBuilderFactory;
import org.springframework.batch.core.configuration.annotation.StepScope;
import org.springframework.batch.core.configuration.support.AutomaticJobRegistrar;
import org.springframework.batch.core.configuration.support.DefaultJobLoader;
import org.springframework.batch.core.configuration.support.GenericApplicationContextFactory;
import org.springframework.batch.core.configuration.support.MapJobRegistry;
import org.springframework.batch.core.explore.support.JobExplorerFactoryBean;
import org.springframework.batch.core.launch.support.SimpleJobLauncher;
import org.springframework.batch.core.repository.support.JobRepositoryFactoryBean;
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
	public static org.springframework.batch.core.scope.StepScope stepScope() {
		return new org.springframework.batch.core.scope.StepScope();
	}

	@Bean
	public BOMIgnoringBufferedReaderFactory bufferedReaderFactory() {
		return new BOMIgnoringBufferedReaderFactory();
	}

	@Bean
	public SimpleJobLauncher asynchronousJobLauncher(
			JobRepository jobRepository,
			@Qualifier("poolTaskExecutor") TaskExecutor taskExecutor) {
		SimpleJobLauncher jobLauncher = new SimpleJobLauncher();
		jobLauncher.setJobRepository(jobRepository);
		jobLauncher.setTaskExecutor(taskExecutor);
		return jobLauncher;
	}

	@Bean(name = "poolTaskExecutor")
	public ThreadPoolTaskExecutor poolTaskExecutor() {
		ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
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
		JobRepositoryFactoryBean jobRepository = new JobRepositoryFactoryBean();
		jobRepository.setDataSource(dataSource);
		jobRepository.setTransactionManager(transactionManager);
		jobRepository.setDatabaseType("MySQL");
		return jobRepository;
	}

	@Bean
	public JobExplorerFactoryBean jobExplorer(DataSource dataSource) {
		JobExplorerFactoryBean jobExplorer = new JobExplorerFactoryBean();
		jobExplorer.setDataSource(dataSource);
		return jobExplorer;
	}

	@Bean
	public MapJobRegistry jobRegistry() {
		return new MapJobRegistry();
	}

	@Bean
	public AutomaticJobRegistrar jobLoader(ApplicationContext applicationContext, JobRegistry jobRegistry) {
		GenericApplicationContextFactory[] factories = {
				new GenericApplicationContextFactory(ReindexJobConfiguration.class),
				new GenericApplicationContextFactory(FlatFileCreatorJobConfiguration.class),
				new GenericApplicationContextFactory(DarwinCoreArchiveHarvestingJobConfiguration.class),
				new GenericApplicationContextFactory(DarwinCoreArchiveCreatorJobConfiguration.class),
				new GenericApplicationContextFactory(CalculateDerivedPropertiesJobConfiguration.class)
		};
		for (GenericApplicationContextFactory factory : factories) {
			factory.setApplicationContext(applicationContext);
		}

		DefaultJobLoader defaultJobLoader = new DefaultJobLoader();
		defaultJobLoader.setJobRegistry(jobRegistry);

		AutomaticJobRegistrar jobLoader = new AutomaticJobRegistrar();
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

	@Bean
	@StepScope
	public ChunkPerformanceLoggingListener chunkPerformanceLoggingListener() {
		return new ChunkPerformanceLoggingListener();
	}
}
