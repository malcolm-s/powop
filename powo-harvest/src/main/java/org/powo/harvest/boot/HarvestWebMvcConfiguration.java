package org.powo.harvest.boot;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.PropertySource;
import org.springframework.orm.jpa.support.OpenEntityManagerInViewFilter;
import org.springframework.http.converter.HttpMessageConverters;
import org.springframework.http.converter.json.JacksonJsonHttpMessageConverter;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

@Configuration
@EnableWebMvc
@PropertySource(value = "classpath:META-INF/spring/application.properties", ignoreResourceNotFound = true)
@ComponentScan(basePackages = "org.powo.harvest.controller")
public class HarvestWebMvcConfiguration implements WebMvcConfigurer {

	private final ObjectMapper objectMapper;

	public HarvestWebMvcConfiguration(ObjectMapper objectMapper) {
		this.objectMapper = objectMapper;
	}

	@Bean
	public OpenEntityManagerInViewFilter openSessionInViewFilter() {
		var filter = new OpenEntityManagerInViewFilter();
		filter.setEntityManagerFactoryBeanName("entityManagerFactory");
		return filter;
	}

	@Override
	public void configureMessageConverters(HttpMessageConverters.ServerBuilder builder) {
		builder.withJsonConverter(new JacksonJsonHttpMessageConverter((JsonMapper) objectMapper));
	}

	@Override
	public void addCorsMappings(CorsRegistry registry) {
		registry.addMapping("/api/1/**")
				.allowedMethods("GET", "POST", "HEAD", "DELETE", "OPTIONS");
	}
}
