package org.powo.harvest.service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.powo.api.job.JobExecutionInfo;
import org.springframework.batch.core.job.JobExecution;
import org.springframework.batch.core.job.JobInstance;
import org.springframework.batch.core.repository.explore.JobExplorer;
import org.springframework.stereotype.Service;

/**
 * Reads recent Spring Batch executions for the admin pages.
 */
@Service
public class JobExecutionService {

	private final JobExplorer jobExplorer;

	public JobExecutionService(final JobExplorer jobExplorer) {
		this.jobExplorer = jobExplorer;
	}

	public List<JobExecutionInfo> recentRuns(final int limit) {
		var runs = new ArrayList<JobExecutionInfo>();
		for (String jobName : jobExplorer.getJobNames()) {
			for (JobInstance instance : jobExplorer.getJobInstances(jobName, 0, limit)) {
				for (JobExecution execution : jobExplorer.getJobExecutions(instance)) {
					runs.add(new JobExecutionInfo(execution));
				}
			}
		}
		runs.sort(Comparator.comparing(JobExecutionInfo::getId, Comparator.<Long>reverseOrder()));
		return runs.stream().limit(limit).toList();
	}

	public Map<String, JobExecutionInfo> latestRunsByResource(final int limit) {
		var latest = new HashMap<String, JobExecutionInfo>();
		for (var run : recentRuns(limit)) {
			if (run.getResource() != null) {
				latest.putIfAbsent(run.getResource(), run);
			}
		}
		return latest;
	}
}
