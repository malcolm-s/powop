package org.powo.harvest.jobconfig;

import org.hibernate.SessionFactory;
import org.powo.api.TaxonService;
import org.powo.job.dwc.taxon.CalculateDerivedPropertiesProcessor;
import org.powo.model.Taxon;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.Step;
import org.springframework.batch.core.configuration.annotation.JobBuilderFactory;
import org.springframework.batch.core.configuration.annotation.StepBuilderFactory;
import org.springframework.batch.core.configuration.annotation.StepScope;
import org.springframework.batch.item.database.HibernateCursorItemReader;
import org.springframework.batch.item.database.HibernateItemWriter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.PropertySource;

@Configuration
@PropertySource(value = "classpath:META-INF/spring/application.properties", ignoreResourceNotFound = true)
public class CalculateDerivedPropertiesJobConfiguration {

	@Bean
	@StepScope
	public HibernateCursorItemReader<Long> itemReader(
			SessionFactory sessionFactory,
			@Value("#{jobParameters['query.string']}") String queryString) {
		HibernateCursorItemReader<Long> reader = new HibernateCursorItemReader<>();
		reader.setSessionFactory(sessionFactory);
		reader.setQueryString(queryString);
		return reader;
	}

	@Bean
	public CalculateDerivedPropertiesProcessor itemProcessor(TaxonService taxonService) {
		CalculateDerivedPropertiesProcessor processor = new CalculateDerivedPropertiesProcessor();
		processor.setTaxonService(taxonService);
		return processor;
	}

	@Bean
	public HibernateItemWriter<Taxon> itemWriter(SessionFactory sessionFactory) {
		HibernateItemWriter<Taxon> writer = new HibernateItemWriter<>();
		writer.setSessionFactory(sessionFactory);
		return writer;
	}

	@Bean
	public Step calculateDerived(
			StepBuilderFactory stepBuilderFactory,
			HibernateCursorItemReader<Long> itemReader,
			CalculateDerivedPropertiesProcessor itemProcessor,
			HibernateItemWriter<Taxon> itemWriter) {
		return stepBuilderFactory.get("calculateDerived")
				.<Long, Taxon>chunk(10)
				.reader(itemReader)
				.processor(itemProcessor)
				.writer(itemWriter)
				.build();
	}

	@Bean
	public Job calculateDerivedPropertiesJob(
			JobBuilderFactory jobBuilderFactory,
			Step calculateDerived) {
		return jobBuilderFactory.get("CalculateDerivedProperties")
				.start(calculateDerived)
				.build();
	}
}
