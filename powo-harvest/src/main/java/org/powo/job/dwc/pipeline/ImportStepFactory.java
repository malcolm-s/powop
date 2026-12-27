package org.powo.job.dwc.pipeline;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.powo.job.dwc.exception.DarwinCoreProcessingException;
import org.powo.model.BaseData;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.Step;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.core.step.tasklet.Tasklet;
import org.springframework.batch.infrastructure.item.ItemWriter;
import org.springframework.batch.infrastructure.item.file.FlatFileParseException;
import org.springframework.transaction.PlatformTransactionManager;

/**
 * Builds one chunk step per import definition and the tasklet steps.
 */
public final class ImportStepFactory {

	private static final int CHUNK_SIZE = 100;

	private final JobRepository jobRepository;

	private final PlatformTransactionManager transactionManager;

	private final ImportDefinitions definitions;

	private final ImportSession session;

	private final DwcaItemReader reader;

	private final ImportProcessor processor;

	private final ItemWriter<BaseData> itemWriter;

	private final ImportStepListeners listeners;

	private final Map<String, Step> steps = new HashMap<>();

	private final List<Step> extensionSteps = new ArrayList<>();

	public ImportStepFactory(JobRepository jobRepository, PlatformTransactionManager transactionManager,
			ImportDefinitions definitions, ImportSession session, DwcaItemReader reader,
			ImportProcessor processor, ItemWriter<BaseData> itemWriter, ImportStepListeners listeners) {
		this.jobRepository = jobRepository;
		this.transactionManager = transactionManager;
		this.definitions = definitions;
		this.session = session;
		this.reader = reader;
		this.processor = processor;
		this.itemWriter = new PendingLinkWriter(itemWriter, session);
		this.listeners = listeners;
		buildSteps();
	}

	private void buildSteps() {
		for (var definition : definitions.all()) {
			steps.put(definition.stepName(), chunkStep(definition));
		}
		for (var definition : definitions.extensions()) {
			extensionSteps.add(steps.get(definition.stepName()));
		}
	}

	private Step chunkStep(ImportDefinition<?> definition) {
		var builder = new StepBuilder(definition.stepName(), jobRepository)
				.<DarwinCoreRecord, BaseData>chunk(CHUNK_SIZE, transactionManager)
				.reader(reader)
				.processor(processor)
				.writer(itemWriter)
				.faultTolerant()
				.skipLimit(definition.skipLimit())
				.skip(DarwinCoreProcessingException.class)
				.skip(FlatFileParseException.class);
		builder.listener((Object) listeners.exceptionListener());
		builder.listener((Object) session);
		builder.listener((Object) listeners.performanceListener());
		return builder.build();
	}

	public Step step(String stepName) {
		var step = steps.get(stepName);
		if (step == null) {
			throw new IllegalArgumentException("No step built for: " + stepName);
		}
		return step;
	}

	public List<Step> extensionSteps() {
		return extensionSteps;
	}

	public Step taskletStep(String stepName, Tasklet tasklet) {
		return new StepBuilder(stepName, jobRepository)
				.tasklet(tasklet, transactionManager)
				.listener((Object) listeners.performanceListener())
				.build();
	}

}
