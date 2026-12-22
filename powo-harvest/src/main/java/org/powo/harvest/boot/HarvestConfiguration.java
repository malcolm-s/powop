package org.powo.harvest.boot;

import java.util.HashMap;

import javax.sql.DataSource;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;

import org.apache.commons.dbcp2.BasicDataSource;
import org.apache.solr.client.solrj.SolrClient;
import org.apache.solr.client.solrj.impl.HttpSolrClient;
import org.gbif.ecat.parser.NameParser;
import org.powo.model.marshall.json.CustomObjectMapperFactory;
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
import org.springframework.context.annotation.PropertySources;
import org.springframework.context.support.PropertySourcesPlaceholderConfigurer;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.orm.jpa.JpaTransactionManager;
import org.springframework.orm.jpa.LocalContainerEntityManagerFactoryBean;
import org.springframework.orm.jpa.SharedEntityManagerCreator;
import org.springframework.orm.jpa.vendor.HibernateJpaVendorAdapter;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.transaction.annotation.EnableTransactionManagement;

import liquibase.integration.spring.SpringLiquibase;

@Configuration
@EnableTransactionManagement
@EnableScheduling
@EnableJpaRepositories(basePackages = "org.powo.persistence.repository")
@PropertySources({
		@PropertySource(value = "classpath:META-INF/spring/application.properties"),
		@PropertySource(value = "classpath:META-INF/spring/test.properties", ignoreResourceNotFound = true)
})
@ComponentScan(basePackages = "org.powo", excludeFilters = {
		@ComponentScan.Filter(type = FilterType.REGEX, pattern = "org\\.powo\\.harvest\\.boot\\..*"),
		@ComponentScan.Filter(type = FilterType.REGEX, pattern = "org\\.powo\\.harvest\\.jobconfig\\..*"),
		@ComponentScan.Filter(type = FilterType.REGEX, pattern = "org\\.powo\\..*TestConfiguration")
})
public class HarvestConfiguration {

	@Bean
	public static PropertySourcesPlaceholderConfigurer propertySourcesPlaceholderConfigurer() {
		return new PropertySourcesPlaceholderConfigurer();
	}

	@Bean
	public org.springframework.validation.beanvalidation.LocalValidatorFactoryBean globalValidator() {
		return new org.springframework.validation.beanvalidation.LocalValidatorFactoryBean();
	}

	@Bean
	public SimpleClientHttpRequestFactory requestFactory() {
		return new SimpleClientHttpRequestFactory();
	}

	@Bean
	public JpaTransactionManager transactionManager(EntityManagerFactory entityManagerFactory) {
		return new JpaTransactionManager(entityManagerFactory);
	}

	@Bean
	public EntityManager entityManager(EntityManagerFactory entityManagerFactory) {
		return SharedEntityManagerCreator.createSharedEntityManager(entityManagerFactory);
	}

	@Bean
	public SolrIndexingInterceptor solrIndexingInterceptor(SolrClient solrClient, ApplicationContext applicationContext) {
		return new SolrIndexingInterceptor(solrClient, applicationContext);
	}

	@Bean(name = "entityManagerFactory")
	@DependsOn("springLiquibase")
	public LocalContainerEntityManagerFactoryBean entityManagerFactory(
			DataSource dataSource,
			@Qualifier("solrIndexingInterceptor") SolrIndexingInterceptor solrIndexingInterceptor,
			@Value("${liquibase.default.schema.name}") String defaultSchema,
			@Value("${solr.indexing.enabled:false}") boolean solrIndexingEnabled) {
		var entityManagerFactory = new LocalContainerEntityManagerFactoryBean();
		entityManagerFactory.setDataSource(dataSource);
		entityManagerFactory.setPackagesToScan("org.powo.model");
		entityManagerFactory.setJpaVendorAdapter(new HibernateJpaVendorAdapter());

		var jpaProperties = new HashMap<String, Object>();
		jpaProperties.put("hibernate.hbm2ddl.auto", "none");
		jpaProperties.put("hibernate.default_schema", defaultSchema);
		jpaProperties.put("hibernate.generate_statistics", "false");
		jpaProperties.put("hibernate.jdbc.time_zone", "UTC");
		jpaProperties.put("hibernate.jdbc.batch_size", "5000");
		jpaProperties.put("hibernate.order_inserts", "true");
		jpaProperties.put("hibernate.order_updates", "true");
		if (solrIndexingEnabled) {
			jpaProperties.put("hibernate.session_factory.interceptor", solrIndexingInterceptor);
		}
		entityManagerFactory.setJpaPropertyMap(jpaProperties);
		return entityManagerFactory;
	}

	@Bean
	public HttpSolrClient solrClient(@Value("${solr.url}") String solrUrl) {
		return new HttpSolrClient.Builder(solrUrl).build();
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

	@Bean(name = "dataSource", destroyMethod = "close")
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
		dataSource.setValidationQuery("SELECT 1");
		return dataSource;
	}

	@Bean
	public NameParser nameParser() {
		return new NameParser();
	}

	@Bean(name = "objectMapper")
	public CustomObjectMapperFactory objectMapper() {
		return new CustomObjectMapperFactory();
	}
}
