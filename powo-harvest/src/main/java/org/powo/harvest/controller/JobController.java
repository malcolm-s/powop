package org.powo.harvest.controller;

import java.util.List;

import org.powo.api.job.JobExecutionInfo;
import org.powo.harvest.service.HarvestRunService;
import org.powo.harvest.service.JobExecutionService;
import org.powo.model.StepExecution;
import org.powo.model.marshall.json.ApiErrorResponse;
import org.springframework.batch.core.job.JobExecution;
import org.springframework.batch.core.repository.explore.JobExplorer;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

@RestController
@RequestMapping(path = "/api/1/job", produces = "application/json")
public class JobController {

	private final HarvestRunService harvestRunService;

	private final JobExplorer jobExplorer;

	private final JobExecutionService jobExecutionService;

	private final ObjectMapper jobExecutionMapper = JsonMapper.builder()
			.addMixIn(org.springframework.batch.core.step.StepExecution.class, StepExecution.class)
			.build();

	public JobController(
			final HarvestRunService harvestRunService,
			final JobExplorer jobExplorer,
			final JobExecutionService jobExecutionService) {
		this.harvestRunService = harvestRunService;
		this.jobExplorer = jobExplorer;
		this.jobExecutionService = jobExecutionService;
	}

	@PostMapping(path = "/run")
	public ResponseEntity<ApiErrorResponse> runAll() {
		try {
			harvestRunService.runAll();
			return new ResponseEntity<>(HttpStatus.ACCEPTED);
		} catch (IllegalStateException e) {
			return conflict(e);
		}
	}

	@PostMapping(path = "/reindex")
	public ResponseEntity<ApiErrorResponse> runReindex() {
		try {
			harvestRunService.runReindex();
			return new ResponseEntity<>(HttpStatus.ACCEPTED);
		} catch (IllegalStateException e) {
			return conflict(e);
		}
	}

	@GetMapping(path = "/running")
	public ResponseEntity<Boolean> isRunning() {
		return new ResponseEntity<>(harvestRunService.isRunning(), HttpStatus.OK);
	}

	@GetMapping(path = "/runs")
	public ResponseEntity<List<JobExecutionInfo>> listRuns(
			@RequestParam(value = "limit", required = false, defaultValue = "100") Integer limit) {
		return new ResponseEntity<>(jobExecutionService.recentRuns(limit), HttpStatus.OK);
	}

	@GetMapping(path = "/runs/{id}")
	public ResponseEntity<String> getRun(@PathVariable Long id) throws JacksonException {
		JobExecution execution = jobExplorer.getJobExecution(id);
		if (execution == null) {
			return new ResponseEntity<>(HttpStatus.NOT_FOUND);
		}
		return new ResponseEntity<>(jobExecutionMapper.writeValueAsString(execution), HttpStatus.OK);
	}

	private static ResponseEntity<ApiErrorResponse> conflict(IllegalStateException e) {
		return new ResponseEntity<>(ApiErrorResponse.builder()
				.error("Conflict")
				.message(e.getMessage())
				.build(), HttpStatus.CONFLICT);
	}
}
