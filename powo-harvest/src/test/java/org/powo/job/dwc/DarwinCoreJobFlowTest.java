package org.powo.job.dwc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import org.junit.jupiter.api.Test;
import org.powo.harvest.common.HarvestRunListener;
import org.powo.harvest.jobconfig.DarwinCoreJobFlow;
import org.powo.job.dwc.pipeline.ImportSessionTestFixture;
import org.powo.job.dwc.pipeline.ImportStepFactoryTest;

public class DarwinCoreJobFlowTest {

	@Test
	public void testBuildsHarvestJob() {
		var fixture = new ImportSessionTestFixture();
		fixture.replay();
		var factory = ImportStepFactoryTest.createFactory(fixture);
		var flow = new DarwinCoreJobFlow(
				new org.springframework.batch.core.repository.support.ResourcelessJobRepository(),
				factory,
				new SetTemporaryFilenamesTasklet("/tmp/powo-test-spool"),
				new DownloadArchiveTasklet(null),
				new UnpackArchiveTasklet(null),
				new ReadArchiveMetadataTasklet(null),
				new DeleteHarvestFilesTasklet(),
				new HarvestRunListener(null));
		var job = flow.build();
		assertNotNull(job);
		assertEquals("DarwinCoreArchiveHarvesting", job.getName());
		fixture.verify();
	}

}
