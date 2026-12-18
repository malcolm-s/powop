package org.powo.harvest.boot;

import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.filter.HiddenHttpMethodFilter;
import org.springframework.web.filter.ShallowEtagHeaderFilter;

import ch.qos.logback.classic.helpers.MDCInsertingServletFilter;

@Configuration
public class HarvestWebConfiguration {

	@Bean
	public FilterRegistrationBean<MDCInsertingServletFilter> mdcInsertingServletFilter() {
		var registration = new FilterRegistrationBean<>(new MDCInsertingServletFilter());
		registration.addUrlPatterns("/*");
		registration.setOrder(1);
		return registration;
	}

	@Bean
	public FilterRegistrationBean<ShallowEtagHeaderFilter> shallowEtagHeaderFilter() {
		var registration = new FilterRegistrationBean<>(new ShallowEtagHeaderFilter());
		registration.addUrlPatterns("/*");
		registration.setOrder(2);
		return registration;
	}

	@Bean
	public FilterRegistrationBean<HiddenHttpMethodFilter> hiddenHttpMethodFilter() {
		var registration = new FilterRegistrationBean<>(new HiddenHttpMethodFilter());
		registration.addUrlPatterns("/*");
		registration.setOrder(3);
		return registration;
	}
}
