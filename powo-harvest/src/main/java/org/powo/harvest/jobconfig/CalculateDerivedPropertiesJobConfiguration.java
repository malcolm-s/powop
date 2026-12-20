package org.powo.harvest.jobconfig;

import jakarta.persistence.EntityManagerFactory;
import org.hibernate.SessionFactory;
import org.powo.harvest.common.HibernateSessionItemWriter;
import org.powo.job.dwc.taxon.CalculateDerivedPropertiesProcessor;
import org.powo.model.Taxon;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.Step;
import org.springframework.batch.core.configuration.annotation.StepScope;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.item.database.JpaCursorItemReader;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.PropertySource;
import org.springframework.transaction.PlatformTransactionManager;

@Configuration
@PropertySource(value = "classpath:META-INF/spring/application.properties", ignoreResourceNotFound = true)
public class CalculateDerivedPropertiesJobConfiguration {

	@Bean
	@StepScope
	public JpaCursorItemReader<Long> itemReader(
			@Qualifier("sessionFactory") EntityManagerFactory entityManagerFactory,
			@Value("#{jobParameters['query.string']}") String queryString) {
		var reader = new JpaCursorItemReader<Long>();
		reader.setEntityManagerFactory(entityManagerFactory);
		reader.setQueryString(queryString);
		return reader;
	}

	@Bean
	public HibernateSessionItemWriter<Taxon> itemWriter(@Qualifier("sessionFactory") SessionFactory sessionFactory) {
		var writer = new HibernateSessionItemWriter<Taxon>();
		writer.setSessionFactory(sessionFactory);
		writer.setClearSession(true);
		return writer;
	}

	@Bean
	public Step calculateDerived(
			JobRepository jobRepository,
			PlatformTransactionManager transactionManager,
			JpaCursorItemReader<Long> itemReader,
			CalculateDerivedPropertiesProcessor itemProcessor,
			HibernateSessionItemWriter<Taxon> itemWriter) {
		return new StepBuilder("calculateDerived", jobRepository)
				.<Long, Taxon>chunk(10, transactionManager)
				.reader(itemReader)
				.processor(itemProcessor)
				.writer(itemWriter)
				.build();
	}

	@Bean
	public Job calculateDerivedPropertiesJob(
			JobRepository jobRepository,
			Step calculateDerived) {
		return new JobBuilder("CalculateDerivedProperties", jobRepository)
				.start(calculateDerived)
				.build();
	}
}
