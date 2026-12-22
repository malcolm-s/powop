package org.powo.harvest.boot;

import javax.sql.DataSource;

import org.powo.test.DataManagementSupport;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Scope;
import org.springframework.jdbc.core.JdbcTemplate;

@Configuration
@Import({ HarvestConfiguration.class, HarvestBatchConfiguration.class })
public class HarvestTestConfiguration {

	@Bean
	public JdbcTemplate jdbcTemplate(DataSource dataSource) {
		return new JdbcTemplate(dataSource);
	}

	@Bean
	@Scope("prototype")
	public DataManagementSupport dataManagementSupport() {
		return new DataManagementSupport();
	}
}
