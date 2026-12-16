package org.powo.portal.boot;

import org.powo.portal.CORSFilter;
import org.springframework.boot.web.server.ErrorPage;
import org.springframework.boot.web.server.ErrorPageRegistrar;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.orm.hibernate5.support.OpenSessionInViewFilter;
import org.springframework.web.filter.HiddenHttpMethodFilter;
import org.springframework.web.filter.ShallowEtagHeaderFilter;

import ch.qos.logback.classic.helpers.MDCInsertingServletFilter;

@Configuration
public class PortalWebConfiguration {

	@Bean
	public FilterRegistrationBean<MDCInsertingServletFilter> mdcInsertingServletFilter() {
		FilterRegistrationBean<MDCInsertingServletFilter> registration = new FilterRegistrationBean<>(
				new MDCInsertingServletFilter());
		registration.addUrlPatterns("/*");
		registration.setOrder(1);
		return registration;
	}

	@Bean
	public FilterRegistrationBean<ShallowEtagHeaderFilter> shallowEtagHeaderFilter() {
		FilterRegistrationBean<ShallowEtagHeaderFilter> registration = new FilterRegistrationBean<>(
				new ShallowEtagHeaderFilter());
		registration.addUrlPatterns("/*");
		registration.setOrder(2);
		return registration;
	}

	@Bean
	public FilterRegistrationBean<HiddenHttpMethodFilter> hiddenHttpMethodFilter() {
		FilterRegistrationBean<HiddenHttpMethodFilter> registration = new FilterRegistrationBean<>(
				new HiddenHttpMethodFilter());
		registration.addUrlPatterns("/*");
		registration.setOrder(3);
		return registration;
	}

	@Bean
	public FilterRegistrationBean<OpenSessionInViewFilter> openSessionInViewFilter() {
		FilterRegistrationBean<OpenSessionInViewFilter> registration = new FilterRegistrationBean<>(
				new OpenSessionInViewFilter());
		registration.addUrlPatterns("/*");
		registration.setOrder(4);
		return registration;
	}

	@Bean
	public FilterRegistrationBean<CORSFilter> corsFilter() {
		FilterRegistrationBean<CORSFilter> registration = new FilterRegistrationBean<>(new CORSFilter());
		registration.addUrlPatterns("/api/*");
		registration.setOrder(5);
		return registration;
	}

	@Bean
	public ErrorPageRegistrar errorPageRegistrar() {
		return registry -> registry.addErrorPages(
				new ErrorPage(HttpStatus.BAD_REQUEST, "/generic-error"),
				new ErrorPage(HttpStatus.NOT_FOUND, "/not-found-error"),
				new ErrorPage(HttpStatus.METHOD_NOT_ALLOWED, "/generic-error"),
				new ErrorPage(HttpStatus.NOT_ACCEPTABLE, "/generic-error"),
				new ErrorPage(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "/generic-error"),
				new ErrorPage(HttpStatus.INTERNAL_SERVER_ERROR, "/generic-error"),
				new ErrorPage(HttpStatus.SERVICE_UNAVAILABLE, "/generic-error"));
	}
}
