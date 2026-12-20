package org.powo.harvest.auth;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
public class WebSecurityConfig {

	@Value("${harvester.username}")
	private String username;

	@Value("${harvester.password}")
	private String password;

	private final RestAuthenticationEntryPoint entryPoint;

	public WebSecurityConfig(final RestAuthenticationEntryPoint entryPoint) {
		this.entryPoint = entryPoint;
	}

	@Bean
	public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
		http
		.csrf(csrf -> csrf.disable())
		.exceptionHandling(exception -> exception.authenticationEntryPoint(entryPoint))
		.authorizeHttpRequests(authorize -> authorize
			.requestMatchers(HttpMethod.POST, "/api/1/**").authenticated()
			.requestMatchers(HttpMethod.DELETE, "/api/1/**").authenticated()
			.anyRequest().permitAll())
		.httpBasic(Customizer.withDefaults())
		.logout(Customizer.withDefaults());
		return http.build();
	}

	@Bean
	public UserDetailsService userDetailsService() {
		var user = User.withUsername(username)
			.password("{noop}" + password)
			.roles("USER", "PERMISSION_ADMINISTRATE")
			.build();
		return new InMemoryUserDetailsManager(user);
	}
}
