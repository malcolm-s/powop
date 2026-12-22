package org.powo.harvest.jobconfig;

import jakarta.persistence.EntityManagerFactory;

import org.apache.solr.client.solrj.SolrClient;
import org.apache.solr.common.SolrInputDocument;
import org.powo.harvest.common.ChunkPerformanceLoggingListener;
import org.powo.harvest.common.HarvestRunListener;
import org.powo.harvest.common.SolrOptimizingTasklet;
import org.powo.harvest.common.SolrSuggesterIndexingTasklet;
import org.powo.job.reindex.ReindexTaxaQueryProvider;
import org.powo.job.reindex.SolrDocumentWriter;
import org.powo.job.reindex.TaxonToSolrInputDocumentProcessor;
import org.powo.model.Taxon;
import org.springframework.batch.core.listener.ChunkListener;
import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.step.Step;
import org.springframework.batch.core.listener.StepExecutionListener;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.core.configuration.annotation.StepScope;
import org.springframework.batch.infrastructure.item.database.JpaPagingItemReader;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.PropertySource;
import org.springframework.transaction.PlatformTransactionManager;

@Configuration
@PropertySource(value = "classpath:META-INF/spring/application.properties", ignoreResourceNotFound = true)
public class ReindexJobConfiguration {


	@Bean
	@StepScope
	public JpaPagingItemReader<Taxon> taxonItemReader(
			@Qualifier("entityManagerFactory") EntityManagerFactory entityManagerFactory,
			ReindexTaxaQueryProvider queryProvider) {
		var reader = new JpaPagingItemReader<Taxon>(entityManagerFactory);
		reader.setPageSize(1000);
		reader.setQueryProvider(queryProvider);
		return reader;
	}

	@Bean
	public SolrSuggesterIndexingTasklet nameSuggesterIndexingTasklet(SolrClient solrClient) {
		return new SolrSuggesterIndexingTasklet(solrClient, "scientific-name");
	}

	@Bean
	public SolrSuggesterIndexingTasklet commonNameSuggesterIndexingTasklet(SolrClient solrClient) {
		return new SolrSuggesterIndexingTasklet(solrClient, "common-name");
	}

	@Bean
	public SolrSuggesterIndexingTasklet descriptionSuggesterIndexingTasklet(SolrClient solrClient) {
		return new SolrSuggesterIndexingTasklet(solrClient, "characteristic");
	}

	@Bean
	public Step reIndex(
			JobRepository jobRepository,
			PlatformTransactionManager transactionManager,
			JpaPagingItemReader<Taxon> taxonItemReader,
			TaxonToSolrInputDocumentProcessor reindexTaxonToSolrInputDocumentProcessor,
			SolrDocumentWriter reindexSolrDocumentWriter,
			ChunkPerformanceLoggingListener chunkPerformanceLoggingListener) {
		return new StepBuilder("reIndex", jobRepository)
				.<Taxon, SolrInputDocument>chunk(1000, transactionManager)
				.reader(taxonItemReader)
				.processor(reindexTaxonToSolrInputDocumentProcessor)
				.writer(reindexSolrDocumentWriter)
				.listener((StepExecutionListener) chunkPerformanceLoggingListener)
				.listener((ChunkListener) chunkPerformanceLoggingListener)
				.build();
	}

	@Bean
	public Step optimizeIndex(
			JobRepository jobRepository,
			PlatformTransactionManager transactionManager,
			SolrOptimizingTasklet solrOptimizingTasklet,
			ChunkPerformanceLoggingListener chunkPerformanceLoggingListener) {
		return new StepBuilder("optimizeIndex", jobRepository)
				.tasklet(solrOptimizingTasklet, transactionManager)
				.listener((StepExecutionListener) chunkPerformanceLoggingListener)
				.build();
	}

	@Bean
	public Step indexNamesSuggester(
			JobRepository jobRepository,
			PlatformTransactionManager transactionManager,
			@Qualifier("nameSuggesterIndexingTasklet") SolrSuggesterIndexingTasklet nameSuggesterIndexingTasklet,
			ChunkPerformanceLoggingListener chunkPerformanceLoggingListener) {
		return new StepBuilder("indexNamesSuggester", jobRepository)
				.tasklet(nameSuggesterIndexingTasklet, transactionManager)
				.listener((StepExecutionListener) chunkPerformanceLoggingListener)
				.build();
	}

	@Bean
	public Step indexCommonNamesSuggester(
			JobRepository jobRepository,
			PlatformTransactionManager transactionManager,
			@Qualifier("commonNameSuggesterIndexingTasklet") SolrSuggesterIndexingTasklet commonNameSuggesterIndexingTasklet,
			ChunkPerformanceLoggingListener chunkPerformanceLoggingListener) {
		return new StepBuilder("indexCommonNamesSuggester", jobRepository)
				.tasklet(commonNameSuggesterIndexingTasklet, transactionManager)
				.listener((StepExecutionListener) chunkPerformanceLoggingListener)
				.build();
	}

	@Bean
	public Step indexDescriptionSuggester(
			JobRepository jobRepository,
			PlatformTransactionManager transactionManager,
			@Qualifier("descriptionSuggesterIndexingTasklet") SolrSuggesterIndexingTasklet descriptionSuggesterIndexingTasklet,
			ChunkPerformanceLoggingListener chunkPerformanceLoggingListener) {
		return new StepBuilder("indexDescriptionSuggester", jobRepository)
				.tasklet(descriptionSuggesterIndexingTasklet, transactionManager)
				.listener((StepExecutionListener) chunkPerformanceLoggingListener)
				.build();
	}

	@Bean
	public Job reIndexJob(
			JobRepository jobRepository,
			@Qualifier("reIndex") Step reIndex,
			@Qualifier("optimizeIndex") Step optimizeIndex,
			@Qualifier("indexNamesSuggester") Step indexNamesSuggester,
			@Qualifier("indexCommonNamesSuggester") Step indexCommonNamesSuggester,
			@Qualifier("indexDescriptionSuggester") Step indexDescriptionSuggester,
			HarvestRunListener harvestRunListener) {
		return new JobBuilder("ReIndex", jobRepository)
				.start(reIndex)
				.next(optimizeIndex)
				.next(indexNamesSuggester)
				.next(indexCommonNamesSuggester)
				.next(indexDescriptionSuggester)
				.listener(harvestRunListener)
				.build();
	}
}
