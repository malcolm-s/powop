package org.powo.job.common;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.apache.solr.client.solrj.SolrClient;
import org.apache.solr.client.solrj.SolrQuery;
import org.gbif.ecat.voc.Rank;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.experimental.categories.Category;
import org.junit.runner.RunWith;
import org.powo.test.SolrTest;
import org.powo.api.job.JobExecutionException;
import org.powo.api.job.JobLauncher;
import org.powo.factories.JobRequestFactory;
import org.powo.model.Taxon;
import org.powo.model.constants.Location;
import org.powo.model.constants.TaxonomicStatus;
import org.powo.model.registry.Organisation;
import org.powo.persistence.AbstractPersistenceTest;
import org.powo.harvest.boot.HarvestTestConfiguration;
import org.springframework.batch.core.BatchStatus;
import org.springframework.batch.core.repository.explore.JobExplorer;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.annotation.DirtiesContext.ClassMode;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit4.SpringJUnit4ClassRunner;

@Category(SolrTest.class)
@RunWith(SpringJUnit4ClassRunner.class)
@ContextConfiguration(classes = HarvestTestConfiguration.class)
@DirtiesContext(classMode = ClassMode.AFTER_CLASS)
public class ReIndexingJobIntegrationTest extends AbstractPersistenceTest {

	@Autowired
	private JobLauncher jobLauncher;

	@Autowired
	private SolrClient solrServer;

	@Autowired
	private JobExplorer jobExplorer;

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
	public void tearDown() throws Exception {
		doTearDown();
		solrServer.deleteByQuery("*:*");
	}

	@Test
	public final void testReindex() throws Exception, JobExecutionException {
		jobLauncher.launch(JobRequestFactory.reindex());
		assertTrue("Reindex job did not complete successfully", reindexSuccessful());

		var results = solrServer.query(new SolrQuery("*:*")).getResults();
		assertEquals("There should be 2 indexed taxa", 2L, results.getNumFound());
	}

	private boolean reindexSuccessful() throws InterruptedException {
		var deadline = System.currentTimeMillis() + 20_000;
		while (System.currentTimeMillis() < deadline) {
			for (var instance : jobExplorer.getJobInstances(JobRequestFactory.REINDEX_JOB, 0, 100)) {
				for (var execution : jobExplorer.getJobExecutions(instance)) {
					if (BatchStatus.COMPLETED.equals(execution.getStatus())) {
						return true;
					}
					if (BatchStatus.FAILED.equals(execution.getStatus())
							|| BatchStatus.ABANDONED.equals(execution.getStatus())) {
						return false;
					}
				}
			}
			Thread.sleep(1000);
		}
		return false;
	}
}
