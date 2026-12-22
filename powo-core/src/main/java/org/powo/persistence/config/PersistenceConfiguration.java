package org.powo.persistence.config;

import java.util.HashMap;
import java.util.Map;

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
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.DependsOn;
import org.springframework.core.env.Environment;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.orm.jpa.JpaTransactionManager;
import org.springframework.orm.jpa.LocalContainerEntityManagerFactoryBean;
import org.springframework.orm.jpa.SharedEntityManagerCreator;
import org.springframework.orm.jpa.vendor.HibernateJpaVendorAdapter;
import org.springframework.transaction.annotation.EnableTransactionManagement;

import liquibase.integration.spring.SpringLiquibase;

@Configuration
@EnableTransactionManagement
@EnableJpaRepositories(basePackages = "org.powo.persistence.repository")
public class PersistenceConfiguration {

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
			@Value("${solr.indexing.enabled:false}") boolean solrIndexingEnabled,
			Environment environment) {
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
		putIfPresent(jpaProperties, environment, "hibernate.generate_statistics");
		putIfPresent(jpaProperties, environment, "hibernate.jdbc.time_zone");
		putIfPresent(jpaProperties, environment, "hibernate.jdbc.batch_size");
		putIfPresent(jpaProperties, environment, "hibernate.order_inserts");
		putIfPresent(jpaProperties, environment, "hibernate.order_updates");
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
			@Value("${liquibase.drop.database.first}") boolean dropFirst,
			@Value("${liquibase.default.schema.name}") String defaultSchema) {
		var springLiquibase = new SpringLiquibase();
		springLiquibase.setDataSource(dataSource);
		springLiquibase.setChangeLog("classpath:" + changelog);
		springLiquibase.setDropFirst(dropFirst);
		springLiquibase.setDefaultSchema(defaultSchema);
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

	private static void putIfPresent(Map<String, Object> properties, Environment environment, String name) {
		var value = environment.getProperty(name);
		if (value != null) {
			properties.put(name, value);
		}
	}
}
