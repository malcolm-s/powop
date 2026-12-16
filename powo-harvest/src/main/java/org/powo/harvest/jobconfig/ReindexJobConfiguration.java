package org.powo.harvest.jobconfig;

import javax.persistence.EntityManagerFactory;

import org.apache.solr.client.solrj.SolrClient;
import org.apache.solr.common.SolrInputDocument;
import org.powo.harvest.common.ChunkPerformanceLoggingListener;
import org.powo.harvest.common.CompositeJobStatusListener;
import org.powo.harvest.common.JobSequenceListener;
import org.powo.harvest.common.SolrOptimizingTasklet;
import org.powo.harvest.common.SolrSuggesterIndexingTasklet;
import org.powo.harvest.common.StepStatusListener;
import org.powo.job.LoggingWriter;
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
import org.springframework.batch.item.database.orm.JpaQueryProvider;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.PropertySource;
import org.springframework.orm.jpa.LocalContainerEntityManagerFactoryBean;
import org.springframework.orm.jpa.vendor.HibernateJpaVendorAdapter;

@Configuration
@PropertySource(value = "classpath:META-INF/spring/application.properties", ignoreResourceNotFound = true)
public class ReindexJobConfiguration {

	@Bean
	public LocalContainerEntityManagerFactoryBean entityManagerFactory(javax.sql.DataSource dataSource) {
		LocalContainerEntityManagerFactoryBean entityManagerFactory = new LocalContainerEntityManagerFactoryBean();
		entityManagerFactory.setDataSource(dataSource);
		entityManagerFactory.setPackagesToScan("org.powo.model");
		entityManagerFactory.setJpaVendorAdapter(new HibernateJpaVendorAdapter());
		return entityManagerFactory;
	}

	@Bean
	@StepScope
	public JpaPagingItemReader<Taxon> taxonItemReader(
			@Qualifier("entityManagerFactory") EntityManagerFactory entityManagerFactory,
			@Qualifier("queryProvider") JpaQueryProvider queryProvider) {
		JpaPagingItemReader<Taxon> reader = new JpaPagingItemReader<>();
		reader.setEntityManagerFactory(entityManagerFactory);
		reader.setPageSize(1000);
		reader.setQueryProvider(queryProvider);
		return reader;
	}

	@Bean
	@StepScope
	public ReindexTaxaQueryProvider queryProvider() {
		return new ReindexTaxaQueryProvider();
	}

	@Bean
	@StepScope
	public TaxonToSolrInputDocumentProcessor reindexTaxonToSolrInputDocumentProcessor() {
		return new TaxonToSolrInputDocumentProcessor();
	}

	@Bean
	@StepScope
	public SolrDocumentWriter reindexSolrDocumentWriter() {
		return new SolrDocumentWriter();
	}

	@Bean
	@StepScope
	public LoggingWriter reindexLoggingWriter() {
		return new LoggingWriter();
	}

	@Bean
	public SolrSuggesterIndexingTasklet nameSuggesterIndexingTasklet(SolrClient solrClient) {
		SolrSuggesterIndexingTasklet tasklet = new SolrSuggesterIndexingTasklet();
		tasklet.setSolrClient(solrClient);
		tasklet.setSuggester("scientific-name");
		return tasklet;
	}

	@Bean
	public SolrSuggesterIndexingTasklet commonNameSuggesterIndexingTasklet(SolrClient solrClient) {
		SolrSuggesterIndexingTasklet tasklet = new SolrSuggesterIndexingTasklet();
		tasklet.setSolrClient(solrClient);
		tasklet.setSuggester("common-name");
		return tasklet;
	}

	@Bean
	public SolrSuggesterIndexingTasklet descriptionSuggesterIndexingTasklet(SolrClient solrClient) {
		SolrSuggesterIndexingTasklet tasklet = new SolrSuggesterIndexingTasklet();
		tasklet.setSolrClient(solrClient);
		tasklet.setSuggester("characteristic");
		return tasklet;
	}

	@Bean
	public SolrOptimizingTasklet solrOptimizingTasklet(
			SolrClient solrClient,
			@Value("${solr.core}") String core) {
		SolrOptimizingTasklet tasklet = new SolrOptimizingTasklet();
		tasklet.setCore(core);
		tasklet.setSolrClient(solrClient);
		return tasklet;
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
