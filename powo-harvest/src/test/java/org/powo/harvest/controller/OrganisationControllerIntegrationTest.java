package org.powo.harvest.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.After;
import org.junit.Before;
import org.junit.Ignore;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.powo.harvest.boot.HarvestTestConfiguration;
import org.powo.harvest.boot.HarvestWebMvcConfiguration;
import org.powo.model.registry.Organisation;
import org.powo.test.DataManagementSupport;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.orm.jpa.support.OpenEntityManagerInViewFilter;
import org.springframework.http.MediaType;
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
public class OrganisationControllerIntegrationTest {

	@Autowired
	private WebApplicationContext wac;

	@Autowired
	private DataManagementSupport data;

	private MockMvc mvc;

	@Before
	public void setup() throws Exception {
		data.createSource("org1", "http://org1.com", "Org 1");
		data.createSource("org2", "http://org2.com", "Org 2");
		data.createSource("org3", "http://org3.com", "Org 3");
		data.save();
	}

	@Before
	public void setUpMvc() {
		mvc = MockMvcBuilders.webAppContextSetup(wac)
				.addFilters(wac.getBean(OpenEntityManagerInViewFilter.class))
				.build();
	}
	@After
	public void tearDown() {
		data.clear();
	}

	@Ignore
	@Test
	public void testValidCreate() throws Exception {
		Organisation org = Organisation.builder()
				.description("blargedy blarg blarg")
				.abbreviation("BLG")
				.subject("stuff")
				.title("Blarg")
				.bibliographicCitation("1983 Blarg L.")
				.build();
		org.setIdentifier("blarg");

		mvc.perform(post("/api/1/organisation")
				.contentType(MediaType.APPLICATION_JSON)
				.content(objectToJsonString(org)))
		.andExpect(status().isCreated());
	}

	@Ignore
	@Test
	public void testInvalidCreate() throws Exception {
		Organisation org = Organisation.builder()
				.description("blargedy blarg blarg")
				.subject("stuff")
				.title("Blarg")
				.bibliographicCitation("1983 Blarg L.")
				.build();
		org.setIdentifier("blarg");

		mvc.perform(post("/api/1/organisation")
				.contentType(MediaType.APPLICATION_JSON)
				.content(objectToJsonString(org)))
		.andExpect(status().isBadRequest())
		.andExpect(jsonPath("$.validationErrors.abbreviation").value("may not be empty"));
	}

	private String objectToJsonString(Object obj) throws Exception {
		var mapper = JsonMapper.builder()
				.changeDefaultPropertyInclusion(inclusion -> inclusion.withValueInclusion(Include.NON_NULL))
				.build();
		return mapper.writeValueAsString(obj);
	}
}
