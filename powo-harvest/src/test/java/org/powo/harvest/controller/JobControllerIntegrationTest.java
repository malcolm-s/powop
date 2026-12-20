package org.powo.harvest.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.Test;
import org.springframework.http.MediaType;

public class JobControllerIntegrationTest extends AbstractControllerTest {

	@Test
	public void listRuns() throws Exception {
		mvc.perform(get("/api/1/job/runs").accept(MediaType.APPLICATION_JSON_UTF8))
		.andExpect(status().isOk())
		.andExpect(content().contentType(MediaType.APPLICATION_JSON_UTF8))
		.andExpect(jsonPath("$").isArray());
	}

	@Test
	public void missingRun() throws Exception {
		mvc.perform(get("/api/1/job/runs/999999").accept(MediaType.APPLICATION_JSON_UTF8))
		.andExpect(status().isNotFound());
	}

	@Test
	public void running() throws Exception {
		mvc.perform(get("/api/1/job/running").accept(MediaType.APPLICATION_JSON_UTF8))
		.andExpect(status().isOk())
		.andExpect(content().string("false"));
	}
}
