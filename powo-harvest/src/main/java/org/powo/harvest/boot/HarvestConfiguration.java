package org.powo.harvest.boot;

import org.gbif.ecat.parser.NameParser;
import org.powo.model.marshall.json.CustomObjectMapperFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.FilterType;
import org.springframework.context.annotation.Primary;
import org.springframework.context.annotation.PropertySource;
import org.springframework.context.annotation.PropertySources;
import org.springframework.context.support.PropertySourcesPlaceholderConfigurer;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.scheduling.annotation.EnableScheduling;

@Configuration
@EnableScheduling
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
	@Primary
	public org.springframework.validation.beanvalidation.LocalValidatorFactoryBean globalValidator() {
		return new org.springframework.validation.beanvalidation.LocalValidatorFactoryBean();
	}

	@Bean
	public SimpleClientHttpRequestFactory requestFactory() {
		return new SimpleClientHttpRequestFactory();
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
