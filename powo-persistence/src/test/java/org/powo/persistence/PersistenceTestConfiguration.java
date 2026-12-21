package org.powo.persistence;

import java.util.Properties;

import javax.sql.DataSource;

import org.apache.commons.dbcp2.BasicDataSource;
import org.apache.solr.client.solrj.SolrClient;
import org.apache.solr.client.solrj.impl.HttpSolrClient;
import org.powo.persistence.hibernate.SolrIndexingInterceptor;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.DependsOn;
import org.springframework.context.annotation.FilterType;
import org.springframework.context.annotation.PropertySource;
import org.springframework.context.support.PropertySourcesPlaceholderConfigurer;
import org.hibernate.SessionFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.orm.jpa.hibernate.HibernateTransactionManager;
import org.springframework.orm.jpa.hibernate.LocalSessionFactoryBean;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

import liquibase.integration.spring.SpringLiquibase;

@Configuration
@EnableTransactionManagement
@PropertySource(value = "classpath:test.properties", ignoreResourceNotFound = true)
@ComponentScan(basePackages = "org.powo", excludeFilters = {
		@ComponentScan.Filter(type = FilterType.ANNOTATION, classes = Controller.class),
		@ComponentScan.Filter(type = FilterType.REGEX, pattern = "org\\.powo\\.persistence\\..*TestConfiguration")
})
public class PersistenceTestConfiguration {

	@Bean
	public static PropertySourcesPlaceholderConfigurer propertySourcesPlaceholderConfigurer() {
		var configurer = new PropertySourcesPlaceholderConfigurer();
		configurer.setIgnoreUnresolvablePlaceholders(true);
		return configurer;
	}

	@Bean
	public LocalValidatorFactoryBean globalValidator() {
		return new LocalValidatorFactoryBean();
	}

	@Bean
	public BasicDataSource dataSource(
			@Value("${jdbc.driver.classname}") String driverClassName,
			@Value("${jdbc.driver.url}") String url,
			@Value("${jdbc.driver.username}") String username,
			@Value("${jdbc.driver.password}") String password) {
		var dataSource = new BasicDataSource();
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
		var springLiquibase = new SpringLiquibase();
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
	public SolrIndexingInterceptor solrIndexingInterceptor(@Qualifier("solrClient") SolrClient solrClient,
			ApplicationContext applicationContext) {
		return new SolrIndexingInterceptor(solrClient, applicationContext);
	}

	@Bean
	public HttpSolrClient solrClient(@Value("${solr.url}") String solrUrl) {
		return new HttpSolrClient.Builder(solrUrl).build();
	}

	@Bean
	@DependsOn("springLiquibase")
	public LocalSessionFactoryBean sessionFactory(
			DataSource dataSource,
			@Qualifier("solrIndexingInterceptor") SolrIndexingInterceptor solrIndexingInterceptor,
			@Value("${liquibase.default.schema.name}") String defaultSchema,
			@Value("${solr.indexing.enabled:false}") boolean solrIndexingEnabled) {
		var sessionFactory = new LocalSessionFactoryBean();
		sessionFactory.setDataSource(dataSource);
		var hibernateProperties = new Properties();
		hibernateProperties.setProperty("hibernate.hbm2ddl.auto", "none");
		hibernateProperties.setProperty("hibernate.default_schema", defaultSchema);
		hibernateProperties.setProperty("hibernate.id.db_structure_naming_strategy", "legacy");
		sessionFactory.setHibernateProperties(hibernateProperties);
		sessionFactory.setAnnotatedClasses(
				org.powo.model.Annotation.class,
				org.powo.model.Concept.class,
				org.powo.model.Description.class,
				org.powo.model.Distribution.class,
				org.powo.model.Identification.class,
				org.powo.model.Identifier.class,
				org.powo.model.Image.class,
				org.powo.model.MeasurementOrFact.class,
				org.powo.model.Place.class,
				org.powo.model.Reference.class,
				org.powo.model.Taxon.class,
				org.powo.model.TypeAndSpecimen.class,
				org.powo.model.VernacularName.class,
				org.powo.model.registry.Organisation.class,
				org.powo.model.registry.Resource.class);
		sessionFactory.setAnnotatedPackages("org.powo.model");
		if (solrIndexingEnabled) {
			sessionFactory.setEntityInterceptor(solrIndexingInterceptor);
		}
		return sessionFactory;
	}

	@Bean
	public HibernateTransactionManager transactionManager(SessionFactory sessionFactory) {
		var transactionManager = new HibernateTransactionManager();
		transactionManager.setSessionFactory(sessionFactory);
		return transactionManager;
	}
}
