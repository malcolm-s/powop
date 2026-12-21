package org.powo.harvest.boot;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.PropertySource;
import org.springframework.orm.hibernate5.support.OpenSessionInViewFilter;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
@EnableWebMvc
@PropertySource(value = "classpath:META-INF/spring/application.properties", ignoreResourceNotFound = true)
@ComponentScan(basePackages = "org.powo.harvest.controller")
public class HarvestWebMvcConfiguration implements WebMvcConfigurer {

	@Bean
	public OpenSessionInViewFilter openSessionInViewFilter() {
		var filter = new OpenSessionInViewFilter();
		filter.setSessionFactoryBeanName("sessionFactory");
		return filter;
	}

	@Override
	public void addCorsMappings(CorsRegistry registry) {
		registry.addMapping("/api/1/**")
				.allowedMethods("GET", "POST", "HEAD", "DELETE", "OPTIONS");
	}
}
