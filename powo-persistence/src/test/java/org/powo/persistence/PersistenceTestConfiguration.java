package org.powo.persistence;

import java.util.Properties;

import javax.sql.DataSource;

import org.apache.commons.dbcp2.BasicDataSource;
import org.apache.solr.client.solrj.SolrClient;
import org.apache.solr.client.solrj.impl.HttpSolrClient;
import org.powo.api.JobConfigurationService;
import org.powo.api.JobListService;
import org.powo.model.validators.JobListValidator;
import org.powo.persistence.hibernate.SolrIndexingInterceptor;
import org.springframework.batch.core.repository.dao.JdbcJobExecutionDao;
import org.springframework.batch.core.repository.dao.JdbcJobInstanceDao;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.DependsOn;
import org.springframework.context.annotation.FilterType;
import org.springframework.context.annotation.PropertySource;
import org.springframework.context.support.PropertySourcesPlaceholderConfigurer;
import org.hibernate.SessionFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.incrementer.DataFieldMaxValueIncrementer;
import org.springframework.jdbc.support.incrementer.MySQLMaxValueIncrementer;
import org.springframework.orm.hibernate5.HibernateTransactionManager;
import org.springframework.orm.hibernate5.LocalSessionFactoryBean;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

import liquibase.integration.spring.SpringLiquibase;

@Configuration
@EnableTransactionManagement
@PropertySource(value = "classpath:test.properties", ignoreResourceNotFound = true)
@ComponentScan(basePackages = "org.powo", excludeFilters = {
		@ComponentScan.Filter(type = FilterType.ANNOTATION, classes = Controller.class),
		@ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE, classes = JobListService.class),
		@ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE, classes = JobConfigurationService.class),
		@ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE, classes = JobListValidator.class),
		@ComponentScan.Filter(type = FilterType.REGEX, pattern = "org\\.powo\\.persistence\\..*TestConfiguration")
})
public class PersistenceTestConfiguration {

	@Bean
	public static PropertySourcesPlaceholderConfigurer propertySourcesPlaceholderConfigurer() {
		PropertySourcesPlaceholderConfigurer configurer = new PropertySourcesPlaceholderConfigurer();
		configurer.setIgnoreUnresolvablePlaceholders(true);
		return configurer;
	}

	@Bean
	public LocalValidatorFactoryBean globalValidator() {
		return new LocalValidatorFactoryBean();
	}

	@Bean
	@DependsOn("springLiquibase")
	public BasicDataSource dataSource(
			@Value("${jdbc.driver.classname}") String driverClassName,
			@Value("${jdbc.driver.url}") String url,
			@Value("${jdbc.driver.username}") String username,
			@Value("${jdbc.driver.password}") String password) {
		BasicDataSource dataSource = new BasicDataSource();
		dataSource.setDriverClassName(driverClassName);
		dataSource.setUrl(url);
		dataSource.setUsername(username);
		dataSource.setPassword(password);
		return dataSource;
	}

	@Bean
	public SpringLiquibase springLiquibase(
			DataSource dataSource,
			@Value("${liquibase.changelog}") String changelog,
			@Value("${liquibase.drop.database.first}") boolean dropFirst) {
		SpringLiquibase springLiquibase = new SpringLiquibase();
		springLiquibase.setDataSource(dataSource);
		springLiquibase.setChangeLog("classpath:" + changelog);
		springLiquibase.setDropFirst(dropFirst);
		return springLiquibase;
	}

	@Bean
	public JdbcTemplate simpleJdbcTemplate(DataSource dataSource) {
		return new JdbcTemplate(dataSource);
	}

	@Bean
	public MySQLMaxValueIncrementer jobExecutionIncrementer(DataSource dataSource) {
		return new MySQLMaxValueIncrementer(dataSource, "BATCH_JOB_EXECUTION_SEQ", "ID");
	}

	@Bean
	public MySQLMaxValueIncrementer jobIncrementer(DataSource dataSource) {
		return new MySQLMaxValueIncrementer(dataSource, "BATCH_JOB_SEQ", "ID");
	}

	@Bean
	public JdbcJobInstanceDao jdbcJobInstanceDao(
			@Qualifier("simpleJdbcTemplate") JdbcTemplate simpleJdbcTemplate,
			@Qualifier("jobIncrementer") DataFieldMaxValueIncrementer jobIncrementer) {
		JdbcJobInstanceDao dao = new JdbcJobInstanceDao();
		dao.setJdbcTemplate(simpleJdbcTemplate);
		dao.setJobIncrementer(jobIncrementer);
		return dao;
	}

	@Bean
	public JdbcJobExecutionDao jdbcJobExecutionDao(
			@Qualifier("simpleJdbcTemplate") JdbcTemplate simpleJdbcTemplate,
			@Qualifier("jobExecutionIncrementer") DataFieldMaxValueIncrementer jobExecutionIncrementer) {
		JdbcJobExecutionDao dao = new JdbcJobExecutionDao();
		dao.setJdbcTemplate(simpleJdbcTemplate);
		dao.setJobExecutionIncrementer(jobExecutionIncrementer);
		return dao;
	}

	@Bean
	public SolrIndexingInterceptor solrIndexingInterceptor(@Qualifier("solrClient") SolrClient solrClient) {
		SolrIndexingInterceptor interceptor = new SolrIndexingInterceptor();
		interceptor.setSolrClient(solrClient);
		return interceptor;
	}

	@Bean
	public HttpSolrClient solrClient() {
		return new HttpSolrClient.Builder("http://127.0.0.1:18983/solr/powop").build();
	}

	@Bean
	public LocalSessionFactoryBean sessionFactory(
			DataSource dataSource,
			@Qualifier("solrIndexingInterceptor") SolrIndexingInterceptor solrIndexingInterceptor,
			@Value("${liquibase.default.schema.name}") String defaultSchema) {
		LocalSessionFactoryBean sessionFactory = new LocalSessionFactoryBean();
		sessionFactory.setDataSource(dataSource);
		Properties hibernateProperties = new Properties();
		hibernateProperties.setProperty("hibernate.hbm2ddl.auto", "none");
		hibernateProperties.setProperty("hibernate.validator.autoregister_listeners", "false");
		hibernateProperties.setProperty("hibernate.default_schema", defaultSchema);
		sessionFactory.setHibernateProperties(hibernateProperties);
		sessionFactory.setAnnotatedClasses(
				org.powo.model.Annotation.class,
				org.powo.model.Concept.class,
				org.powo.model.Description.class,
				org.powo.model.Distribution.class,
				org.powo.model.Identification.class,
				org.powo.model.Identifier.class,
				org.powo.model.Image.class,
				org.powo.model.JobConfiguration.class,
				org.powo.model.JobList.class,
				org.powo.model.MeasurementOrFact.class,
				org.powo.model.Place.class,
				org.powo.model.Reference.class,
				org.powo.model.Taxon.class,
				org.powo.model.TypeAndSpecimen.class,
				org.powo.model.VernacularName.class,
				org.powo.model.registry.Organisation.class,
				org.powo.model.registry.Resource.class);
		sessionFactory.setAnnotatedPackages("org.powo.model");
		sessionFactory.setEntityInterceptor(solrIndexingInterceptor);
		return sessionFactory;
	}

	@Bean
	public HibernateTransactionManager transactionManager(SessionFactory sessionFactory) {
		HibernateTransactionManager transactionManager = new HibernateTransactionManager();
		transactionManager.setSessionFactory(sessionFactory);
		return transactionManager;
	}
}
