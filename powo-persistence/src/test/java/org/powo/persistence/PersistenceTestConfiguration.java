package org.powo.persistence;

import java.util.HashMap;

import javax.sql.DataSource;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;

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
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.orm.jpa.JpaTransactionManager;
import org.springframework.orm.jpa.LocalContainerEntityManagerFactoryBean;
import org.springframework.orm.jpa.SharedEntityManagerCreator;
import org.springframework.orm.jpa.vendor.HibernateJpaVendorAdapter;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

import liquibase.integration.spring.SpringLiquibase;

@Configuration
@EnableTransactionManagement
@EnableJpaRepositories(basePackages = "org.powo.persistence.repository")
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
		if (solrIndexingEnabled) {
			jpaProperties.put("hibernate.session_factory.interceptor", solrIndexingInterceptor);
		}
		entityManagerFactory.setJpaPropertyMap(jpaProperties);
		return entityManagerFactory;
	}

	@Bean
	public EntityManager entityManager(EntityManagerFactory entityManagerFactory) {
		return SharedEntityManagerCreator.createSharedEntityManager(entityManagerFactory);
	}

	@Bean
	public JpaTransactionManager transactionManager(EntityManagerFactory entityManagerFactory) {
		return new JpaTransactionManager(entityManagerFactory);
	}
}
