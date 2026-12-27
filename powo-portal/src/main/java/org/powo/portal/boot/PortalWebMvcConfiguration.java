package org.powo.portal.boot;

import java.util.Arrays;

import org.powo.portal.RequestLoggingInterceptor;
import org.powo.portal.view.helpers.AnalyticsHelper;
import org.powo.portal.view.helpers.AssetHelper;
import org.powo.portal.view.helpers.FormHelper;
import org.powo.portal.view.helpers.ImageHelper;
import org.powo.portal.view.helpers.NameHelper;
import org.powo.portal.view.helpers.OneTrustHelper;
import org.powo.portal.view.helpers.SeoHelper;
import org.powo.portal.view.helpers.TextHelper;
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
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.servlet.mvc.method.annotation.ExceptionHandlerExceptionResolver;
import org.springframework.web.servlet.mvc.support.DefaultHandlerExceptionResolver;

import com.github.jknack.handlebars.context.FieldValueResolver;
import com.github.jknack.handlebars.context.JavaBeanValueResolver;
import com.github.jknack.handlebars.context.MapValueResolver;
import com.github.jknack.handlebars.context.MethodValueResolver;
import com.github.jknack.handlebars.springmvc.HandlebarsViewResolver;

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

	@Bean
	public FormHelper formHelper() {
		return new FormHelper();
	}

	@Bean
	public TextHelper textHelper() {
		return new TextHelper();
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

	@Bean(name = "handlebarsViewResolver")
	public HandlebarsViewResolver handlebarsViewResolver(
			ImageHelper imageHelper,
			NameHelper nameHelper,
			FormHelper formHelper,
			AssetHelper assetHelper,
			OneTrustHelper oneTrustHelper,
			AnalyticsHelper analyticsHelper,
			SeoHelper seoHelper,
			TextHelper textHelper) {
		var viewResolver = new HandlebarsViewResolver();
		viewResolver.setOrder(1);
		viewResolver.setPrefix("classpath:/templates/");
		viewResolver.setFailOnMissingFile(false);
		viewResolver.setValueResolvers(
				JavaBeanValueResolver.INSTANCE,
				MapValueResolver.INSTANCE,
				FieldValueResolver.INSTANCE,
				MethodValueResolver.INSTANCE);
		viewResolver.setHelperSources(Arrays.asList(
				imageHelper,
				nameHelper,
				formHelper,
				assetHelper,
				oneTrustHelper,
				analyticsHelper,
				seoHelper,
				textHelper));
		viewResolver.setBindI18nToMessageSource(true);
		return viewResolver;
	}
}
