package org.powo.portal.boot;

import java.util.Properties;

import javax.sql.DataSource;

import org.apache.commons.dbcp2.BasicDataSource;
import org.apache.solr.client.solrj.SolrClient;
import org.apache.solr.client.solrj.impl.HttpSolrClient;
import org.powo.api.JobConfigurationService;
import org.powo.api.JobListService;
import org.powo.model.Annotation;
import org.powo.model.Concept;
import org.powo.model.Description;
import org.powo.model.Distribution;
import org.powo.model.Identification;
import org.powo.model.Identifier;
import org.powo.model.Image;
import org.powo.model.JobConfiguration;
import org.powo.model.JobList;
import org.powo.model.MeasurementOrFact;
import org.powo.model.Place;
import org.powo.model.Reference;
import org.powo.model.Taxon;
import org.powo.model.TypeAndSpecimen;
import org.powo.model.VernacularName;
import org.powo.model.registry.Organisation;
import org.powo.model.registry.Resource;
import org.powo.model.validators.JobListValidator;
import org.powo.persistence.hibernate.SolrIndexingInterceptor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.DependsOn;
import org.springframework.context.annotation.FilterType;
import org.springframework.context.annotation.Profile;
import org.springframework.context.annotation.PropertySource;
import org.springframework.context.support.PropertySourcesPlaceholderConfigurer;
import org.springframework.context.support.ReloadableResourceBundleMessageSource;
import org.springframework.orm.hibernate5.HibernateTransactionManager;
import org.springframework.orm.hibernate5.LocalSessionFactoryBean;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.EnableTransactionManagement;

import liquibase.integration.spring.SpringLiquibase;

@Configuration
@EnableTransactionManagement
@PropertySource(value = "classpath:META-INF/spring/application.properties", ignoreResourceNotFound = true)
@ComponentScan(basePackages = "org.powo", excludeFilters = {
		@ComponentScan.Filter(type = FilterType.ANNOTATION, classes = Controller.class),
		@ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE, classes = {
				JobListService.class,
				JobConfigurationService.class,
				JobListValidator.class
		}),
		@ComponentScan.Filter(type = FilterType.REGEX, pattern = "org\\.powo\\.portal\\.boot\\..*")
})
public class PortalConfiguration {

	@Bean
	public static PropertySourcesPlaceholderConfigurer propertySourcesPlaceholderConfigurer() {
		return new PropertySourcesPlaceholderConfigurer();
	}

	@Bean
	public HibernateTransactionManager transactionManager(org.hibernate.SessionFactory sessionFactory) {
		HibernateTransactionManager transactionManager = new HibernateTransactionManager();
		transactionManager.setSessionFactory(sessionFactory);
		return transactionManager;
	}

	@Bean
	public SolrIndexingInterceptor solrIndexingInterceptor(SolrClient solrClient) {
		SolrIndexingInterceptor interceptor = new SolrIndexingInterceptor();
		interceptor.setSolrClient(solrClient);
		return interceptor;
	}

	@Bean
	public ReloadableResourceBundleMessageSource messageSource() {
		ReloadableResourceBundleMessageSource messageSource = new ReloadableResourceBundleMessageSource();
		messageSource.setBasenames("WEB-INF/i18n/messages", "WEB-INF/i18n/application");
		messageSource.setDefaultEncoding("UTF-8");
		messageSource.setUseCodeAsDefaultMessage(true);
		return messageSource;
	}

	@Bean(name = "sessionFactory")
	@Profile("default")
	@DependsOn("springLiquibase")
	public LocalSessionFactoryBean sessionFactory(
			DataSource dataSource,
			SolrIndexingInterceptor solrIndexingInterceptor,
			@Value("${ehcache.config.location}") String ehcacheConfigLocation,
			@Value("${liquibase.default.schema.name}") String defaultSchema) {
		LocalSessionFactoryBean sessionFactory = new LocalSessionFactoryBean();
		sessionFactory.setDataSource(dataSource);

		Properties hibernateProperties = new Properties();
		hibernateProperties.setProperty("hibernate.hbm2ddl.auto", "none");
		hibernateProperties.setProperty("hibernate.validator.autoregister_listeners", "false");
		hibernateProperties.setProperty("hibernate.cache.provider_configuration_file_resource_path", ehcacheConfigLocation);
		hibernateProperties.setProperty("hibernate.default_schema", defaultSchema);
		sessionFactory.setHibernateProperties(hibernateProperties);

		sessionFactory.setAnnotatedClasses(
				Identifier.class,
				Identification.class,
				Annotation.class,
				Distribution.class,
				Description.class,
				Image.class,
				JobConfiguration.class,
				JobList.class,
				MeasurementOrFact.class,
				Reference.class,
				Taxon.class,
				TypeAndSpecimen.class,
				VernacularName.class,
				Resource.class,
				Organisation.class,
				Place.class,
				Concept.class);
		sessionFactory.setEntityInterceptor(solrIndexingInterceptor);
		sessionFactory.setAnnotatedPackages("org.powo.model");
		return sessionFactory;
	}

	@Bean
	@Profile("default")
	public HttpSolrClient solrClient(@Value("${solr.url}") String solrUrl) {
		return new HttpSolrClient.Builder(solrUrl).build();
	}

	@Bean
	@Profile("default")
	public SpringLiquibase springLiquibase(
			@Value("${liquibase.changelog}") String changelog,
			@Value("${liquibase.drop.database.first}") boolean dropFirst,
			@Value("${liquibase.default.schema.name}") String defaultSchema,
			@org.springframework.beans.factory.annotation.Qualifier("liquibaseDataSource") DataSource liquibaseDataSource) {
		SpringLiquibase springLiquibase = new SpringLiquibase();
		springLiquibase.setDataSource(liquibaseDataSource);
		springLiquibase.setChangeLog("classpath:" + changelog);
		springLiquibase.setDropFirst(dropFirst);
		springLiquibase.setDefaultSchema(defaultSchema);
		return springLiquibase;
	}

	@Bean(name = "liquibaseDataSource", destroyMethod = "close")
	@Profile("default")
	public BasicDataSource liquibaseDataSource(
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

	@Bean(name = "dataSource", destroyMethod = "close")
	@Profile("default")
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
		dataSource.setValidationQuery("SELECT 1");
		return dataSource;
	}
}
