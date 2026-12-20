package org.powo.job.common;

import org.gbif.ecat.voc.Rank;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.powo.api.job.JobExecutionException;
import org.powo.api.job.JobLauncher;
import org.powo.factories.JobRequestFactory;
import org.powo.model.Taxon;
import org.powo.model.constants.Location;
import org.powo.model.constants.TaxonomicStatus;
import org.powo.model.registry.Organisation;
import org.powo.persistence.AbstractPersistenceTest;
import org.powo.harvest.boot.HarvestTestConfiguration;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.annotation.DirtiesContext.ClassMode;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit4.SpringJUnit4ClassRunner;

@RunWith(SpringJUnit4ClassRunner.class)
@ContextConfiguration(classes = HarvestTestConfiguration.class)
@DirtiesContext(classMode = ClassMode.AFTER_CLASS)
public class ReIndexingJobIntegrationTest extends AbstractPersistenceTest {

	@Autowired
	private JobLauncher jobLauncher;

	@Before
	public void setUp() throws Exception {
		Organisation source = createSource("test", "http://test.org", "test");
		Taxon quercus = createTaxon("Quercus", "1", null, null, "Fagaceae", source, new Location[] {});
		quercus.setGenus("Quercus");
		quercus.setTaxonRank(Rank.GENUS);
		quercus.setTaxonomicStatus(TaxonomicStatus.Accepted);
		Taxon quercusAlba = createTaxon("Quercus alba", "2", null, null, "Fagaceae", source, new Location[] {});
		quercusAlba.setGenus("Quercus");
		quercusAlba.setTaxonRank(Rank.GENUS);
		quercusAlba.setTaxonomicStatus(TaxonomicStatus.Accepted);
		doSetUp();
	}

	@After
	public void tearDown() {
		doTearDown();
	}

	@Test
	public final void testReindex() throws Exception, JobExecutionException {
		jobLauncher.launch(JobRequestFactory.reindex());
	}
}
