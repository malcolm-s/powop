package org.powo.harvest.service;

import static org.easymock.EasyMock.createMock;
import static org.easymock.EasyMock.expect;
import static org.easymock.EasyMock.replay;
import static org.easymock.EasyMock.verify;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.batch.core.BatchStatus;
import org.springframework.batch.core.ExitStatus;
import org.springframework.batch.core.job.JobExecution;
import org.springframework.batch.core.job.JobInstance;
import org.springframework.batch.core.job.parameters.JobParametersBuilder;
import org.springframework.batch.core.repository.explore.JobExplorer;

class JobExecutionServiceTest {

	@Test
	void latestRunForResourceCanBeOlderThanTwoHundredExecutions() {
		var explorer = (JobExplorer) createMock(JobExplorer.class);
		expect(explorer.getJobNames()).andReturn(List.of("Harvest"));
		var instances = new ArrayList<JobInstance>();
		for (var i = 1; i <= 205; i++) {
			var instance = new JobInstance(i, "Harvest");
			var parameters = new JobParametersBuilder()
					.addString("resource.identifier", i == 1 ? "old-res" : "res-" + i)
					.toJobParameters();
			var execution = new JobExecution(i, instance, parameters);
			execution.setStatus(BatchStatus.COMPLETED);
			execution.setExitStatus(ExitStatus.COMPLETED);
			var start = LocalDateTime.of(2026, 1, 1, 0, 0).plusMinutes(i);
			execution.setStartTime(start);
			execution.setEndTime(start.plusMinutes(5));
			instance.addJobExecution(execution);
			instances.add(instance);
		}
		var reversed = new ArrayList<>(instances);
		Collections.reverse(reversed);
		for (var instance : reversed) {
			expect(explorer.getJobExecutions(instance)).andReturn(instance.getJobExecutions());
		}
		expect(explorer.getJobInstances("Harvest", 0, 100)).andReturn(reversed.subList(0, 100));
		expect(explorer.getJobInstances("Harvest", 100, 100)).andReturn(reversed.subList(100, 200));
		expect(explorer.getJobInstances("Harvest", 200, 100)).andReturn(reversed.subList(200, 205));
		replay(explorer);

		var service = new JobExecutionService(explorer);
		var latest = service.latestRunsByResource(List.of("old-res"));

		assertEquals(1L, latest.get("old-res").getId());
		assertNotNull(latest.get("old-res").getStartTime());
		assertEquals(300000L, latest.get("old-res").getDuration().getMillis());
		verify(explorer);
	}
}
