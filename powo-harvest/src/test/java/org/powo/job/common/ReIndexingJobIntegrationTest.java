package org.powo.job.common;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.apache.solr.client.solrj.SolrClient;
import org.apache.solr.client.solrj.SolrQuery;
import org.gbif.ecat.voc.Rank;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.extension.ExtendWith;
import org.powo.api.job.JobExecutionException;
import org.powo.api.job.JobLauncher;
import org.powo.factories.JobRequestFactory;
import org.powo.harvest.boot.HarvestTestConfiguration;
import org.powo.model.constants.Location;
import org.powo.model.constants.TaxonomicStatus;
import org.powo.test.DataManagementSupport;
import org.springframework.batch.core.BatchStatus;
import org.springframework.batch.core.repository.explore.JobExplorer;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.annotation.DirtiesContext.ClassMode;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;

@Tag("solr")
@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = HarvestTestConfiguration.class)
@DirtiesContext(classMode = ClassMode.AFTER_CLASS)
public class ReIndexingJobIntegrationTest {

	@Autowired
	private JobLauncher jobLauncher;

	@Autowired
	private DataManagementSupport data;

	@Autowired
	private SolrClient solrServer;

	@Autowired
	private JobExplorer jobExplorer;

	@BeforeEach
	public void setUp() throws Exception {
		var source = data.createSource("test", "http://test.org", "test");
		var quercus = data.createTaxon("Quercus", "1", null, null, "Fagaceae", source, new Location[] {});
		quercus.setGenus("Quercus");
		quercus.setTaxonRank(Rank.GENUS);
		quercus.setTaxonomicStatus(TaxonomicStatus.Accepted);
		var quercusAlba = data.createTaxon("Quercus alba", "2", null, null, "Fagaceae", source, new Location[] {});
		quercusAlba.setGenus("Quercus");
		quercusAlba.setTaxonRank(Rank.GENUS);
		quercusAlba.setTaxonomicStatus(TaxonomicStatus.Accepted);
		data.save();
	}

	@AfterEach
	public void tearDown() throws Exception {
		data.clear();
		solrServer.deleteByQuery("*:*");
	}

	@Test
	public final void testReindex() throws Exception, JobExecutionException {
		jobLauncher.launch(JobRequestFactory.reindex());
		assertTrue(reindexSuccessful(), "Reindex job did not complete successfully");

		var results = solrServer.query(new SolrQuery("*:*")).getResults();
		assertEquals(2L, results.getNumFound(), "There should be 2 indexed taxa");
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
