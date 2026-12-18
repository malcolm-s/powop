package org.powo.harvest.jobconfig;

import javax.persistence.EntityManagerFactory;
import javax.sql.DataSource;

import org.apache.solr.client.solrj.SolrClient;
import org.apache.solr.common.SolrInputDocument;
import org.powo.harvest.common.ChunkPerformanceLoggingListener;
import org.powo.harvest.common.CompositeJobStatusListener;
import org.powo.harvest.common.JobSequenceListener;
import org.powo.harvest.common.SolrOptimizingTasklet;
import org.powo.harvest.common.SolrSuggesterIndexingTasklet;
import org.powo.harvest.common.StepStatusListener;
import org.powo.job.reindex.ReindexTaxaQueryProvider;
import org.powo.job.reindex.SolrDocumentWriter;
import org.powo.job.reindex.TaxonToSolrInputDocumentProcessor;
import org.powo.model.Taxon;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.Step;
import org.springframework.batch.core.configuration.annotation.JobBuilderFactory;
import org.springframework.batch.core.configuration.annotation.StepBuilderFactory;
import org.springframework.batch.core.configuration.annotation.StepScope;
import org.springframework.batch.item.database.JpaPagingItemReader;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.PropertySource;
import org.springframework.orm.jpa.LocalContainerEntityManagerFactoryBean;
import org.springframework.orm.jpa.vendor.HibernateJpaVendorAdapter;

@Configuration
@PropertySource(value = "classpath:META-INF/spring/application.properties", ignoreResourceNotFound = true)
public class ReindexJobConfiguration {

	@Bean
	public LocalContainerEntityManagerFactoryBean entityManagerFactory(DataSource dataSource) {
		var entityManagerFactory = new LocalContainerEntityManagerFactoryBean();
		entityManagerFactory.setDataSource(dataSource);
		entityManagerFactory.setPackagesToScan("org.powo.model");
		entityManagerFactory.setJpaVendorAdapter(new HibernateJpaVendorAdapter());
		return entityManagerFactory;
	}

	@Bean
	@StepScope
	public JpaPagingItemReader<Taxon> taxonItemReader(
			@Qualifier("entityManagerFactory") EntityManagerFactory entityManagerFactory,
			ReindexTaxaQueryProvider queryProvider) {
		var reader = new JpaPagingItemReader<Taxon>();
		reader.setEntityManagerFactory(entityManagerFactory);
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
			StepBuilderFactory stepBuilderFactory,
			JpaPagingItemReader<Taxon> taxonItemReader,
			TaxonToSolrInputDocumentProcessor reindexTaxonToSolrInputDocumentProcessor,
			SolrDocumentWriter reindexSolrDocumentWriter,
			StepStatusListener stepStatusListener,
			ChunkPerformanceLoggingListener chunkPerformanceLoggingListener) {
		return stepBuilderFactory.get("reIndex")
				.<Taxon, SolrInputDocument>chunk(1000)
				.reader(taxonItemReader)
				.processor(reindexTaxonToSolrInputDocumentProcessor)
				.writer(reindexSolrDocumentWriter)
				.listener((Object) stepStatusListener)
				.listener((Object) chunkPerformanceLoggingListener)
				.build();
	}

	@Bean
	public Step optimizeIndex(
			StepBuilderFactory stepBuilderFactory,
			SolrOptimizingTasklet solrOptimizingTasklet,
			ChunkPerformanceLoggingListener chunkPerformanceLoggingListener) {
		return stepBuilderFactory.get("optimizeIndex")
				.tasklet(solrOptimizingTasklet)
				.listener((Object) chunkPerformanceLoggingListener)
				.build();
	}

	@Bean
	public Step indexNamesSuggester(
			StepBuilderFactory stepBuilderFactory,
			@Qualifier("nameSuggesterIndexingTasklet") SolrSuggesterIndexingTasklet nameSuggesterIndexingTasklet,
			ChunkPerformanceLoggingListener chunkPerformanceLoggingListener) {
		return stepBuilderFactory.get("indexNamesSuggester")
				.tasklet(nameSuggesterIndexingTasklet)
				.listener((Object) chunkPerformanceLoggingListener)
				.build();
	}

	@Bean
	public Step indexCommonNamesSuggester(
			StepBuilderFactory stepBuilderFactory,
			@Qualifier("commonNameSuggesterIndexingTasklet") SolrSuggesterIndexingTasklet commonNameSuggesterIndexingTasklet,
			ChunkPerformanceLoggingListener chunkPerformanceLoggingListener) {
		return stepBuilderFactory.get("indexCommonNamesSuggester")
				.tasklet(commonNameSuggesterIndexingTasklet)
				.listener((Object) chunkPerformanceLoggingListener)
				.build();
	}

	@Bean
	public Step indexDescriptionSuggester(
			StepBuilderFactory stepBuilderFactory,
			@Qualifier("descriptionSuggesterIndexingTasklet") SolrSuggesterIndexingTasklet descriptionSuggesterIndexingTasklet,
			ChunkPerformanceLoggingListener chunkPerformanceLoggingListener) {
		return stepBuilderFactory.get("indexDescriptionSuggester")
				.tasklet(descriptionSuggesterIndexingTasklet)
				.listener((Object) chunkPerformanceLoggingListener)
				.build();
	}

	@Bean
	public Job reIndexJob(
			JobBuilderFactory jobBuilderFactory,
			@Qualifier("reIndex") Step reIndex,
			@Qualifier("optimizeIndex") Step optimizeIndex,
			@Qualifier("indexNamesSuggester") Step indexNamesSuggester,
			@Qualifier("indexCommonNamesSuggester") Step indexCommonNamesSuggester,
			@Qualifier("indexDescriptionSuggester") Step indexDescriptionSuggester,
			CompositeJobStatusListener compositeJobListener,
			JobSequenceListener jobSequenceListener) {
		return jobBuilderFactory.get("ReIndex")
				.start(reIndex)
				.next(optimizeIndex)
				.next(indexNamesSuggester)
				.next(indexCommonNamesSuggester)
				.next(indexDescriptionSuggester)
				.listener(compositeJobListener)
				.listener(jobSequenceListener)
				.build();
	}
}
