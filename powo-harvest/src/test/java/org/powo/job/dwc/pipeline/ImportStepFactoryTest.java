package org.powo.job.dwc.pipeline;

import static org.easymock.EasyMock.expect;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.List;

import org.easymock.EasyMock;
import org.junit.jupiter.api.Test;
import org.powo.job.dwc.DwCProcessingExceptionProcessListener;
import org.powo.harvest.common.ChunkPerformanceLoggingListener;
import org.powo.model.BaseData;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.tasklet.Tasklet;
import org.springframework.batch.infrastructure.item.ItemWriter;
import org.springframework.batch.infrastructure.repeat.RepeatStatus;
import org.springframework.core.convert.support.DefaultConversionService;
import org.springframework.transaction.PlatformTransactionManager;

public class ImportStepFactoryTest {

	@SuppressWarnings("unchecked")
	public static ImportStepFactory createFactory(ImportSessionTestFixture fixture) {
		var definitions = ImportDefinitionsTest.configuredDefinitions();
		var jobRepository = (JobRepository) EasyMock.createNiceMock(JobRepository.class);
		var transactionManager = (PlatformTransactionManager) EasyMock.createNiceMock(PlatformTransactionManager.class);
		var writer = (ItemWriter<BaseData>) EasyMock.createNiceMock(ItemWriter.class);
		EasyMock.replay(jobRepository, transactionManager, writer);
		var reader = DwcaItemReader.create(definitions.forStep("importCoreFile"),
				fixture.stepExecution.getJobExecution(), new org.springframework.batch.infrastructure.item.file.DefaultBufferedReaderFactory(),
				new DefaultConversionService());
		var processor = new ImportProcessor(record -> null);
		var listeners = new ImportStepListeners(new DwCProcessingExceptionProcessListener(null),
				new ChunkPerformanceLoggingListener());
		return new ImportStepFactory(jobRepository, transactionManager, definitions, fixture.session,
				reader, processor, writer, listeners);
	}

	@Test
	public void testBuildsConfiguredChunkSteps() {
		var fixture = new ImportSessionTestFixture();
		fixture.replay();
		var factory = createFactory(fixture);
		assertEquals("importCoreFile", factory.step("importCoreFile").getName());
		assertEquals("importLinksOnly", factory.step("importLinksOnly").getName());
		assertEquals("linkTaxonAuthorities", factory.step("linkTaxonAuthorities").getName());
		assertEquals("processDescriptionFile", factory.step("processDescriptionFile").getName());
		assertEquals("processTypeAndSpecimenFile", factory.step("processTypeAndSpecimenFile").getName());
		fixture.verify();
	}

	@Test
	public void testExtensionStepsAreInOrder() {
		var fixture = new ImportSessionTestFixture();
		fixture.replay();
		var factory = createFactory(fixture);
		var names = new ArrayList<String>();
		for (var step : factory.extensionSteps()) {
			names.add(step.getName());
		}
		assertEquals(List.of(
				"processDescriptionFile",
				"processTermFile",
				"processImageFile",
				"processReferenceFile",
				"processIdentifierFile",
				"processIdentificationFile",
				"processDistributionFile",
				"processMeasurementOrFactFile",
				"processVernacularNameFile",
				"processTypeAndSpecimenFile"), names);
		fixture.verify();
	}

	@Test
	public void testMissingStepThrows() {
		var fixture = new ImportSessionTestFixture();
		fixture.replay();
		var factory = createFactory(fixture);
		assertThrows(IllegalArgumentException.class, () -> factory.step("missing"));
		fixture.verify();
	}

	@Test
	public void testTaskletStep() {
		var fixture = new ImportSessionTestFixture();
		fixture.replay();
		var factory = createFactory(fixture);
		var tasklet = (Tasklet) (contribution, context) -> RepeatStatus.FINISHED;
		assertEquals("cleanup", factory.taskletStep("cleanup", tasklet).getName());
		fixture.verify();
	}

}
