package org.powo.harvest.controller;

import java.io.IOException;

import org.junit.Before;
import org.junit.runner.RunWith;
import org.powo.harvest.boot.HarvestWebMvcConfiguration;
import org.powo.harvest.boot.HarvestTestConfiguration;
import org.powo.persistence.AbstractPersistenceTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.orm.jpa.support.OpenEntityManagerInViewFilter;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit4.SpringJUnit4ClassRunner;
import org.springframework.test.context.web.WebAppConfiguration;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import com.fasterxml.jackson.annotation.JsonInclude.Include;
import tools.jackson.databind.json.JsonMapper;

@RunWith(SpringJUnit4ClassRunner.class)
@WebAppConfiguration
@ContextConfiguration(classes = { HarvestTestConfiguration.class, HarvestWebMvcConfiguration.class })
public abstract class AbstractControllerTest extends AbstractPersistenceTest {

	@Autowired
	protected WebApplicationContext wac;

	protected MockMvc mvc;

	@Before
	public void setUpMVC() throws Exception {
		this.mvc = MockMvcBuilders.webAppContextSetup(wac)
				.addFilters(wac.getBean(OpenEntityManagerInViewFilter.class))
				.build();
	}

	protected String objectToJsonString(Object obj) throws IOException {
		var mapper = JsonMapper.builder()
				.changeDefaultPropertyInclusion(inclusion -> inclusion.withValueInclusion(Include.NON_NULL))
				.build();
		return mapper.writeValueAsString(obj);
	}
}
