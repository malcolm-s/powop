package org.powo.harvest.service;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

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

	private static final int PAGE_SIZE = 100;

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

	public Map<String, JobExecutionInfo> latestRunsByResource(final Collection<String> resourceIds) {
		var latest = new HashMap<String, JobExecutionInfo>();
		var wanted = new HashSet<>(resourceIds);
		if (wanted.isEmpty()) {
			return latest;
		}
		for (var jobName : jobExplorer.getJobNames()) {
			collectJobRuns(jobName, wanted, latest);
		}
		return latest;
	}

	private void collectJobRuns(
			final String jobName,
			final Set<String> wanted,
			final Map<String, JobExecutionInfo> latest) {
		var missing = new HashSet<>(wanted);
		var start = 0;
		while (!missing.isEmpty()) {
			var instances = jobExplorer.getJobInstances(jobName, start, PAGE_SIZE);
			if (instances.isEmpty()) {
				return;
			}
			for (var instance : instances) {
				collectInstanceRuns(instance, wanted, missing, latest);
			}
			if (instances.size() < PAGE_SIZE) {
				return;
			}
			start += PAGE_SIZE;
		}
	}

	private void collectInstanceRuns(
			final JobInstance instance,
			final Set<String> wanted,
			final Set<String> missing,
			final Map<String, JobExecutionInfo> latest) {
		for (var execution : jobExplorer.getJobExecutions(instance)) {
			var info = new JobExecutionInfo(execution);
			var resource = info.getResource();
			if (resource == null || !wanted.contains(resource)) {
				continue;
			}
			missing.remove(resource);
			var current = latest.get(resource);
			if (current == null || isNewer(info, current)) {
				latest.put(resource, info);
			}
		}
	}

	private static boolean isNewer(final JobExecutionInfo candidate, final JobExecutionInfo current) {
		if (candidate.getStartTime() != null && current.getStartTime() != null) {
			var byStart = candidate.getStartTime().compareTo(current.getStartTime());
			if (byStart != 0) {
				return byStart > 0;
			}
		}
		return candidate.getId() != null
				&& (current.getId() == null || candidate.getId() > current.getId());
	}
}
