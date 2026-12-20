package org.powo.harvest.service;

import java.util.ArrayDeque;
import java.util.Collections;
import java.util.Comparator;
import java.util.Deque;
import java.util.List;
import java.util.stream.Collectors;

import org.powo.api.ResourceService;
import org.powo.api.job.JobExecutionException;
import org.powo.api.job.JobLaunchRequest;
import org.powo.api.job.JobLauncher;
import org.powo.factories.JobRequestFactory;
import org.powo.model.constants.TaxonMode;
import org.powo.model.registry.Resource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Runs harvest jobs one at a time.
 *
 * A full run harvests names first, then taxonomy, then resources that only add
 * content, and finishes with a reindex. The queue is kept in memory; run
 * history comes from Spring Batch through the JobExplorer.
 */
@Service
public class HarvestRunService {

	private static final Logger log = LoggerFactory.getLogger(HarvestRunService.class);

	private static final Comparator<Resource> RUN_ORDER = Comparator
			.comparing((Resource resource) -> resource.getTaxonMode() == null
					? TaxonMode.NONE : resource.getTaxonMode())
			.thenComparing(resource -> resource.getTitle() == null ? "" : resource.getTitle())
			.thenComparing(resource -> resource.getIdentifier() == null ? "" : resource.getIdentifier());

	private final ResourceService resourceService;

	private final JobLauncher jobLauncher;

	private final Deque<JobLaunchRequest> queue = new ArrayDeque<>();

	private boolean running;

	public HarvestRunService(final ResourceService resourceService, final JobLauncher jobLauncher) {
		this.resourceService = resourceService;
		this.jobLauncher = jobLauncher;
	}

	public synchronized boolean isRunning() {
		return running;
	}

	@Transactional(readOnly = true)
	public synchronized void runAll() {
		ensureNotRunning();
		List<JobLaunchRequest> requests = resourceService.list().stream()
				.sorted(RUN_ORDER)
				.map(JobRequestFactory::harvest)
				.collect(Collectors.toList());
		requests.add(JobRequestFactory.reindex());
		start(requests);
	}

	@Transactional(readOnly = true)
	public synchronized void runResource(final String identifier) {
		ensureNotRunning();
		start(Collections.singletonList(JobRequestFactory.harvest(resourceService.load(identifier))));
	}

	public synchronized void runReindex() {
		ensureNotRunning();
		start(Collections.singletonList(JobRequestFactory.reindex()));
	}

	public synchronized void onJobFinished() {
		if (running) {
			launchNext();
		}
	}

	private void ensureNotRunning() {
		if (running) {
			throw new IllegalStateException("A harvest is already running");
		}
	}

	private void start(List<JobLaunchRequest> requests) {
		queue.addAll(requests);
		running = true;
		launchNext();
	}

	private void launchNext() {
		JobLaunchRequest request = queue.poll();
		if (request == null) {
			running = false;
			return;
		}

		try {
			log.info("Launching {} with parameters {}", request.getJob(), request.getParameters());
			jobLauncher.launch(request);
		} catch (JobExecutionException e) {
			log.error("Could not launch {}", request.getJob(), e);
			launchNext();
		}
	}
}
