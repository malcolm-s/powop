package org.powo.harvest.boot;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.PropertySource;
import org.springframework.http.converter.HttpMessageConverters;
import org.springframework.http.converter.json.JacksonJsonHttpMessageConverter;
import org.springframework.orm.jpa.support.OpenEntityManagerInViewFilter;
import org.springframework.web.multipart.support.StandardServletMultipartResolver;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import gg.jte.ContentType;
import gg.jte.TemplateEngine;
import gg.jte.springframework.boot.autoconfigure.JteProperties;
import gg.jte.springframework.boot.autoconfigure.JteViewResolver;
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

	@Bean
	public TemplateEngine jteTemplateEngine() {
		return TemplateEngine.createPrecompiled(ContentType.Html);
	}

	@Bean
	public JteViewResolver jteViewResolver(TemplateEngine jteTemplateEngine) {
		var properties = new JteProperties();
		properties.setTemplateSuffix(".jte");
		return new JteViewResolver(jteTemplateEngine, properties);
	}

	@Bean
	public StandardServletMultipartResolver multipartResolver() {
		return new StandardServletMultipartResolver();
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

	@Override
	public void addResourceHandlers(ResourceHandlerRegistry registry) {
		registry.addResourceHandler("/admin/assets/**")
				.addResourceLocations("classpath:/static/admin/");
	}
}
