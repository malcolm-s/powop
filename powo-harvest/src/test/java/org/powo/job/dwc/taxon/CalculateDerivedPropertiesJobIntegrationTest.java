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
package org.powo.job.dwc.taxon;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.io.IOException;
import java.util.HashMap;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.powo.harvest.boot.HarvestBatchTestConfiguration;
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
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.annotation.DirtiesContext.ClassMode;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;

/**
 *
 * @author ben
 *
 */
@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = HarvestBatchTestConfiguration.class)
@DirtiesContext(classMode = ClassMode.AFTER_CLASS)
public class CalculateDerivedPropertiesJobIntegrationTest {

	/**
	 *
	 */
	private Logger logger = LoggerFactory.getLogger(
			CalculateDerivedPropertiesJobIntegrationTest.class);

	/**
	 *
	 */
	@Autowired
	private JobRegistry jobRegistry;

	/**
	 *
	 */
	@Autowired
	@Qualifier("syncJobLauncher")
	private JobLauncher jobLauncher;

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
		var parameters = new HashMap<String, JobParameter<?>>();
		parameters.put("query.string", new JobParameter<>("query.string",
				"select t.id from Taxon t join t.parentNameUsage", String.class));
		parameters.put("run.id", new JobParameter<>("run.id", UUID.randomUUID().toString(), String.class));

		var jobParameters = new JobParameters(java.util.Set.copyOf(parameters.values()));

		var job = jobRegistry
				.getJob("CalculateDerivedProperties");
		assertNotNull(job, "CalculateDerivedProperties must not be null");
		JobExecution jobExecution = jobLauncher.run(job, jobParameters);
		assertEquals("COMPLETED", jobExecution.getExitStatus().getExitCode(), "The job should complete successfully");

		for (StepExecution stepExecution : jobExecution.getStepExecutions()) {
			logger.info(stepExecution.getStepName() + " "
					+ stepExecution.getReadCount() + " "
					+ stepExecution.getFilterCount() + " "
					+ stepExecution.getWriteCount());
		}
	}
}
