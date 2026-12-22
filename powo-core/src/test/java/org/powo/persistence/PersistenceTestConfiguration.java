package org.powo.persistence;

import javax.sql.DataSource;

import org.powo.persistence.config.PersistenceConfiguration;
import org.powo.test.DataManagementSupport;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.PropertySource;
import org.springframework.context.annotation.Scope;
import org.springframework.context.support.PropertySourcesPlaceholderConfigurer;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

@SpringBootConfiguration
@Import(PersistenceConfiguration.class)
@PropertySource(value = "classpath:test.properties", ignoreResourceNotFound = true)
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
	public JdbcTemplate simpleJdbcTemplate(DataSource dataSource) {
		return new JdbcTemplate(dataSource);
	}

	@Bean
	@Scope("prototype")
	public DataManagementSupport dataManagementSupport() {
		return new DataManagementSupport();
	}
}
