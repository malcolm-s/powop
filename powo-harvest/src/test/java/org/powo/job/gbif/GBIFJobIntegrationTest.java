/*
 * This is eMonocot, a global online biodiversity information resource.
 *
 * Copyright © 2011–2015 The Board of Trustees of the Royal Botanic Gardens, Kew and The University of Oxford
 *
 * eMonocot is free software: you can redistribute it and/or modify it under the terms of the
 * GNU Affero General Public License as published by the Free Software Foundation, either version 3
 * of the License, or (at your option) any later version.
 *
 * eMonocot is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even
 * the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Affero General Public License for more details.
 *
 * The complete text of the GNU Affero General Public License is in the source repository as the file
 * ‘COPYING’.  It is also available from <http://www.gnu.org/licenses/>.
 */
package org.powo.job.gbif;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static com.github.tomakehurst.wiremock.client.WireMock.*;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Properties;

import jakarta.persistence.EntityManagerFactory;
import org.joda.time.DateTime;
import org.joda.time.base.BaseDateTime;
import org.junit.Before;
import org.junit.Ignore;
import org.junit.Rule;
import org.junit.Test;
import org.junit.experimental.categories.Category;
import org.junit.runner.RunWith;
import org.powo.test.SolrTest;
import org.powo.model.Taxon;
import org.powo.persistence.hibernate.SolrIndexingInterceptor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.powo.harvest.boot.HarvestTestConfiguration;
import org.springframework.batch.core.job.JobExecution;
import org.springframework.batch.core.job.parameters.JobParameter;
import org.springframework.batch.core.job.parameters.JobParameters;
import org.springframework.batch.core.job.parameters.InvalidJobParametersException;
import org.springframework.batch.core.step.StepExecution;
import org.springframework.batch.core.configuration.JobRegistry;
import org.springframework.batch.core.launch.JobLauncher;
import org.springframework.batch.core.launch.NoSuchJobException;
import org.springframework.batch.core.launch.JobExecutionAlreadyRunningException;
import org.springframework.batch.core.launch.JobInstanceAlreadyCompleteException;
import org.springframework.batch.core.launch.JobRestartException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.annotation.DirtiesContext.ClassMode;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit4.SpringJUnit4ClassRunner;

import com.github.tomakehurst.wiremock.junit.WireMockRule;

@Ignore
@Category(SolrTest.class)
@RunWith(SpringJUnit4ClassRunner.class)
@ContextConfiguration(classes = HarvestTestConfiguration.class)
@DirtiesContext(
		classMode = ClassMode.AFTER_CLASS)
public class GBIFJobIntegrationTest {

	private Logger logger = LoggerFactory.getLogger(GBIFJobIntegrationTest.class);

	private final int mockHttpPort = 8088;
	private final String mockHttpUrl = "http://localhost:" + mockHttpPort;

	@Rule
	public WireMockRule wireMockRule = new WireMockRule(mockHttpPort);

	@Autowired
	private JobRegistry jobRegistry;

	@Autowired
	private JobLauncher jobLauncher;

	@Autowired
	private EntityManagerFactory entityManagerFactory;

	@Autowired
	private SolrIndexingInterceptor solrIndexingInterceptor;

	private Properties properties;

	/**
	 * 1288569600 in unix time.
	 */
	private static final BaseDateTime PAST_DATETIME = new DateTime(2010, 11, 1, 9, 0, 0, 0);

	@Before
	public void setUp() throws Exception {
		Resource propertiesFile = new ClassPathResource("META-INF/spring/application.properties");
		properties = new Properties();
		properties.load(propertiesFile.getInputStream());
		File spoolDirectory = new File("./target/spool");
		spoolDirectory.mkdirs();
		spoolDirectory.deleteOnExit();
		stubFor(get(urlEqualTo("/list.xml")).willReturn(aResponse().withStatus(200).withBodyFile("list.xml")));
	}

	/**
	 *
	 * @throws IOException
	 *             if a temporary file cannot be created.
	 * @throws NoSuchJobException
	 *             if SpeciesPageHarvestingJob cannot be located
	 * @throws InvalidJobParametersException
	 *             if the job parameters are invalid
	 * @throws JobInstanceAlreadyCompleteException
	 *             if the job has already completed
	 * @throws JobRestartException
	 *             if the job cannot be restarted
	 * @throws JobExecutionAlreadyRunningException
	 *             if the job is already running
	 */
	@Test
	public final void testNotModifiedResponse() throws IOException,
	NoSuchJobException, JobExecutionAlreadyRunningException,
	JobRestartException, JobInstanceAlreadyCompleteException,
	InvalidJobParametersException {
		var entityManager = entityManagerFactory.createEntityManager();
		try {
			var tx = entityManager.getTransaction();
			tx.begin();
			var taxa = entityManager.createQuery("from Taxon as taxon", Taxon.class).getResultList();
			solrIndexingInterceptor.indexObjects(taxa);
			tx.commit();
		} finally {
			entityManager.close();
		}

		var parameters = new HashMap<String, JobParameter<?>>();
		parameters.put("family", new JobParameter<>("family", "Araceae", String.class));
		parameters.put("authority.name", new JobParameter<>("authority.name", "test", String.class));
		parameters.put("authority.uri", new JobParameter<>("authority.uri", mockHttpUrl + "/list.xml", String.class));
		parameters.put("resource.id", new JobParameter<>("resource.id", "123", String.class));
		parameters.put("authority.last.harvested", new JobParameter<>("authority.last.harvested", Long.toString((GBIFJobIntegrationTest.PAST_DATETIME.getMillis())), String.class));


		var jobParameters = new JobParameters(java.util.Set.copyOf(parameters.values()));

		var job = jobRegistry.getJob("GBIFImport");
		assertNotNull("GBIFImport must not be null", job);
		JobExecution jobExecution = jobLauncher.run(job, jobParameters);
		if(jobExecution.getExitStatus().getExitCode() == "FAILED"){
			logger.info("Errors: " + jobExecution.getFailureExceptions());
		}
		assertEquals("The job should complete successfully",jobExecution.getExitStatus().getExitCode(),"COMPLETED");
		for (StepExecution stepExecution : jobExecution.getStepExecutions()) {
			logger.info(stepExecution.getStepName() + " "
					+ stepExecution.getReadCount() + " "
					+ stepExecution.getFilterCount() + " "
					+ stepExecution.getWriteCount() + " " + stepExecution.getCommitCount());
		}
	}
}
