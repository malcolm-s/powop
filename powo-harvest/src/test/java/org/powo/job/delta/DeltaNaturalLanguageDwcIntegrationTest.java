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
package org.powo.job.delta;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

import java.io.IOException;
import java.util.HashMap;
import java.util.UUID;

import org.junit.Ignore;
import org.junit.Test;
import org.junit.runner.RunWith;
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
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.annotation.DirtiesContext.ClassMode;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit4.SpringJUnit4ClassRunner;

@Ignore
@RunWith(SpringJUnit4ClassRunner.class)
@ContextConfiguration(classes = HarvestTestConfiguration.class)
@DirtiesContext(classMode = ClassMode.AFTER_CLASS)
public class DeltaNaturalLanguageDwcIntegrationTest {

	private Logger logger = LoggerFactory.getLogger(DeltaNaturalLanguageDwcIntegrationTest.class);

	private ClassPathResource specsFile = new ClassPathResource("org/emonocot/job/delta/tonat");

	private ClassPathResource itemsFile = new ClassPathResource("org/emonocot/job/delta/items");

	private ClassPathResource taxonFile = new ClassPathResource("org/emonocot/job/delta/taxon.txt");

	@Autowired
	private JobRegistry jobRegistry;

	@Autowired
	private JobLauncher jobLauncher;

	@Test
	public void testCreateGenericArchive() throws NoSuchJobException,
	JobExecutionAlreadyRunningException, JobRestartException,
	JobInstanceAlreadyCompleteException, InvalidJobParametersException, IOException {
		var parameters = new HashMap<String, JobParameter<?>>();
		parameters.put("specs.file", new JobParameter<>("specs.file", specsFile.getFile().getAbsolutePath(), String.class));
		parameters.put("items.file", new JobParameter<>("items.file", itemsFile.getFile().getAbsolutePath(), String.class));
		parameters.put("taxon.file", new JobParameter<>("taxon.file", taxonFile.getFile().getAbsolutePath(), String.class));
		parameters.put("fields.terminated.by", new JobParameter<>("fields.terminated.by", ",", String.class));
		parameters.put("fields.enclosed.by", new JobParameter<>("fields.enclosed.by", "\"", String.class));
		parameters.put("output.fields", new JobParameter<>("output.fields", "taxonID,description,language,license", String.class));
		parameters.put("taxon.file.skip.lines", new JobParameter<>("taxon.file.skip.lines", "1", String.class));
		parameters.put("taxon.file.field.names", new JobParameter<>("taxon.file.field.names", "taxonID,subfamily,subtribe,tribe,accessRights,bibliographicCitation,created,license,modified,references,rights,rightsHolder,acceptedNameUsage,acceptedNameUsageID,class,datasetID,datasetName,family,genus,infraspecificEpithet,kingdom,nameAccordingTo,namePublishedIn,namePublishedInID,namePublishedInYear,nomenclaturalCode,nomenclaturalStatus,order,originalNameUsage,originalNameUsageID,parentNameUsage,parentNameUsageID,phylum,scientificName,scientificNameAuthorship,scientificNameID,specificEpithet,subgenus,taxonRank,taxonRemarks,taxonomicStatus,verbatimTaxonRank", String.class));
		parameters.put("taxon.file.delimiter", new JobParameter<>("taxon.file.delimiter", "\t", String.class));
		parameters.put("taxon.file.quote.character", new JobParameter<>("taxon.file.quote.character", "\"", String.class));
		parameters.put("description.file.field.names", new JobParameter<>("description.file.field.names", "taxonID,description,license,language,type,rights", String.class));
		parameters.put("description.default.values", new JobParameter<>("description.default.values", "license=http://creativecommons.org/licenses/by-nc-sa/3.0,language=EN,type=general,rights=© Copyright The Board of Trustees\\, Royal Botanic Gardens\\, Kew.", String.class));
		parameters.put("archive.file", new JobParameter<>("archive.file", UUID.randomUUID().toString(), String.class));

		var jobParameters = new JobParameters(java.util.Set.copyOf(parameters.values()));

		var deltaToDwC = jobRegistry.getJob("DeltaToDwC");
		assertNotNull("DeltaToDwC must not be null",  deltaToDwC);
		JobExecution jobExecution = jobLauncher.run(deltaToDwC, jobParameters);
		assertEquals("The job should complete successfully",jobExecution.getExitStatus().getExitCode(),"COMPLETED");
		for (StepExecution stepExecution : jobExecution.getStepExecutions()) {
			logger.info(stepExecution.getStepName() + " "
					+ stepExecution.getReadCount() + " "
					+ stepExecution.getFilterCount() + " "
					+ stepExecution.getWriteCount() + " " + stepExecution.getCommitCount());
		}

	}

}
