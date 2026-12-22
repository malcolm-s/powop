package org.powo.harvest.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Arrays;
import java.util.HashSet;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.powo.harvest.boot.HarvestTestConfiguration;
import org.powo.harvest.boot.HarvestWebMvcConfiguration;
import org.powo.model.constants.ContentType;
import org.powo.model.constants.TaxonMode;
import org.powo.model.registry.Organisation;
import org.powo.model.registry.Resource;
import org.powo.test.DataManagementSupport;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.orm.jpa.support.OpenEntityManagerInViewFilter;
import org.springframework.http.MediaType;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.test.context.web.WebAppConfiguration;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import com.fasterxml.jackson.annotation.JsonInclude.Include;
import tools.jackson.databind.json.JsonMapper;

@ExtendWith(SpringExtension.class)
@WebAppConfiguration
@ContextConfiguration(classes = { HarvestTestConfiguration.class, HarvestWebMvcConfiguration.class })
public class ResourceControllerIntegrationTest {

	Logger log = LoggerFactory.getLogger(ResourceControllerIntegrationTest.class);

	@Autowired
	private WebApplicationContext wac;

	@Autowired
	private DataManagementSupport data;

	private MockMvc mvc;

	private Resource resource;

	private Organisation org;

	@BeforeEach
	public void setUp() throws Exception {
		org = data.createSource("test", "http://test.org", "Test");
		resource = data.createResource(org, "blarg1", "http://blarg.com/1");
		data.createResource(org, "blarg2", "http://blarg.com");
		data.createResource(org, "blargedy", "http://blargedy.com");
		data.save();
	}

	@BeforeEach
	public void setUpMvc() {
		mvc = MockMvcBuilders.webAppContextSetup(wac)
				.addFilters(wac.getBean(OpenEntityManagerInViewFilter.class))
				.build();
	}

	@AfterEach
	public void tearDown() {
		data.clear();
	}

	@Test
	public void list() throws Exception {
		mvc.perform(get("/api/1/resource").accept(MediaType.APPLICATION_JSON))
		.andExpect(status().isOk())
		.andExpect(content().contentType(MediaType.APPLICATION_JSON))
		.andExpect(jsonPath("$.length()").value(3));
	}

	@Test
	public void getResource() throws Exception {
		mvc.perform(get("/api/1/resource/" + resource.getIdentifier()).accept(MediaType.APPLICATION_JSON))
		.andExpect(status().isOk())
		.andExpect(jsonPath("$.identifier").value(resource.getIdentifier()))
		.andExpect(jsonPath("$.taxonMode").value("NONE"))
		.andExpect(jsonPath("$.uri").value(resource.getUri()))
		.andExpect(jsonPath("$.title").value(resource.getTitle()))
		.andExpect(jsonPath("$.organisation").value(org.getIdentifier()));
	}

	@Test
	public void missingResource() throws Exception {
		mvc.perform(get("/api/1/resource/1337").accept(MediaType.APPLICATION_JSON))
		.andExpect(status().isNotFound())
		.andExpect(jsonPath("$.error").value("NotFound"))
		.andExpect(jsonPath("$.message").value("Resource[1337] not found"));
	}

	@Test
	public void runUnknownResource() throws Exception {
		mvc.perform(post("/api/1/resource/unknown/run"))
		.andExpect(status().isNotFound())
		.andExpect(jsonPath("$.error").value("NotFound"));
	}

	@Test
	public void createResource() throws Exception {
		Resource resource = Resource.builder()
				.taxonMode(TaxonMode.NAMES)
				.uri("http://blargedy.org/test.zip")
				.title("Creation Test")
				.organisation(org)
				.build();
		resource.setIdentifier("creation-test");

		mvc.perform(post("/api/1/resource")
				.contentType(MediaType.APPLICATION_JSON)
				.content(objectToJsonString(resource)))
		.andExpect(status().isCreated())
		.andExpect(jsonPath("$.identifier").value("creation-test"))
		.andExpect(jsonPath("$.uri").value(resource.getUri()))
		.andExpect(jsonPath("$.taxonMode").value("NAMES"));
	}

	@Test
	public void invalidUri() throws Exception {
		Resource resource = Resource.builder()
				.title("Creation Test")
				.organisation(org)
				.build();
		resource.setIdentifier("creation-test");

		// No URI
		mvc.perform(post("/api/1/resource")
				.contentType(MediaType.APPLICATION_JSON)
				.content(objectToJsonString(resource)))
		.andExpect(status().isBadRequest())
		.andExpect(jsonPath("$.validationErrors.uri").value("must not be empty"));

		// missing organisation
		resource.setUri("http://blarg.org");
		resource.setOrganisation(null);

		mvc.perform(post("/api/1/resource")
				.contentType(MediaType.APPLICATION_JSON)
				.content(objectToJsonString(resource)))
		.andExpect(status().isBadRequest())
		.andExpect(jsonPath("$.validationErrors.organisation").value("must not be null"));
	}

	@Test
	public void updateResourceKeepsIdentifierAndSavesOptions() throws Exception {
		Resource update = new Resource();
		update.setIdentifier("a-different-identifier");
		update.setTitle("Updated title");
		update.setUri("http://foogleboogle.org/blargedy.zip");
		update.setOrganisation(org);
		update.setTaxonMode(TaxonMode.TAXONOMY);
		update.setImagePrefix("https://images.example.org/");
		update.setSkippedContentTypes(new HashSet<>(Arrays.asList(ContentType.Image, ContentType.Reference)));

		mvc.perform(post("/api/1/resource/" + resource.getIdentifier())
				.contentType(MediaType.APPLICATION_JSON)
				.content(objectToJsonString(update)))
		.andExpect(status().isOk())
		.andExpect(jsonPath("$.identifier").value(resource.getIdentifier()))
		.andExpect(jsonPath("$.title").value("Updated title"))
		.andExpect(jsonPath("$.uri").value("http://foogleboogle.org/blargedy.zip"))
		.andExpect(jsonPath("$.taxonMode").value("TAXONOMY"))
		.andExpect(jsonPath("$.imagePrefix").value("https://images.example.org/"))
		.andExpect(jsonPath("$.skippedContentTypes.length()").value(2));
	}

	private String objectToJsonString(Object obj) throws Exception {
		var mapper = JsonMapper.builder()
				.changeDefaultPropertyInclusion(inclusion -> inclusion.withValueInclusion(Include.NON_NULL))
				.build();
		return mapper.writeValueAsString(obj);
	}
}
