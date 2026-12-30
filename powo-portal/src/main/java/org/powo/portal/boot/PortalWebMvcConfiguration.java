package org.powo.portal.boot;

import org.powo.portal.RequestLoggingInterceptor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.FilterType;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.servlet.config.annotation.ContentNegotiationConfigurer;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.servlet.mvc.method.annotation.ExceptionHandlerExceptionResolver;
import org.springframework.web.servlet.mvc.support.DefaultHandlerExceptionResolver;
import org.springframework.web.servlet.view.InternalResourceViewResolver;

import gg.jte.ContentType;
import gg.jte.TemplateEngine;
import gg.jte.springframework.boot.autoconfigure.JteProperties;
import gg.jte.springframework.boot.autoconfigure.JteViewResolver;

@Configuration
@EnableWebMvc
@ComponentScan(basePackages = "org.powo", useDefaultFilters = false, includeFilters = {
		@ComponentScan.Filter(type = FilterType.ANNOTATION, classes = Controller.class),
		@ComponentScan.Filter(type = FilterType.ANNOTATION, classes = ControllerAdvice.class)
})
public class PortalWebMvcConfiguration implements WebMvcConfigurer {

	@Value("${portal.static.dir:}")
	private String staticDir;

	@Override
	public void addResourceHandlers(ResourceHandlerRegistry registry) {
		if (staticDir == null || staticDir.isBlank()) {
			return;
		}
		var location = "file:" + staticDir.replaceAll("/+$", "") + "/";
		registry.addResourceHandler("/css/**").addResourceLocations(location + "css/");
		registry.addResourceHandler("/js/**").addResourceLocations(location + "js/");
		registry.addResourceHandler("/img/**").addResourceLocations(location + "img/");
		registry.addResourceHandler("/fonts/**").addResourceLocations(location + "fonts/");
	}

	@Override
	public void configureContentNegotiation(ContentNegotiationConfigurer configurer) {
		// HTML view controllers must not declare produces = "text/html". Content
		// negotiation defaults to JSON and ignores Accept, so they would return 406.
		configurer.favorParameter(true);
		configurer.ignoreAcceptHeader(true);
		configurer.defaultContentType(MediaType.APPLICATION_JSON);
		configurer.mediaType("json", MediaType.APPLICATION_JSON);
		configurer.mediaType("xml", MediaType.APPLICATION_XML);
	}

	@Override
	public void addInterceptors(InterceptorRegistry registry) {
		registry.addInterceptor(new RequestLoggingInterceptor())
				.addPathPatterns("/**")
				.excludePathPatterns("/ping");
	}

	@Bean(name = "localHandlerExceptionResolver")
	public ExceptionHandlerExceptionResolver localHandlerExceptionResolver() {
		var resolver = new ExceptionHandlerExceptionResolver();
		resolver.setOrder(0);
		return resolver;
	}

	@Bean(name = "globalHandlerExceptionResolver")
	public DefaultHandlerExceptionResolver globalHandlerExceptionResolver() {
		var resolver = new DefaultHandlerExceptionResolver();
		resolver.setOrder(1);
		return resolver;
	}

	@Bean(name = "jteTemplateEngine")
	public TemplateEngine jteTemplateEngine() {
		return TemplateEngine.createPrecompiled(ContentType.Html);
	}

	@Bean(name = "jteViewResolver")
	public JteViewResolver jteViewResolver(TemplateEngine jteTemplateEngine) {
		var properties = new JteProperties();
		properties.setTemplateSuffix(".jte");
		var viewResolver = new JteViewResolver(jteTemplateEngine, properties);
		viewResolver.setOrder(0);
		viewResolver.setViewNames("portal/*");
		return viewResolver;
	}

	@Bean(name = "defaultViewResolver")
	public InternalResourceViewResolver defaultViewResolver() {
		var viewResolver = new InternalResourceViewResolver();
		viewResolver.setOrder(1);
		return viewResolver;
	}
}
