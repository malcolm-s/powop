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

import java.util.HashMap;
import java.util.UUID;

import org.gbif.ecat.voc.Rank;
import jakarta.persistence.EntityManagerFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.powo.model.Taxon;
import org.powo.model.constants.TaxonomicStatus;
import org.powo.test.DataManagementSupport;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.powo.harvest.boot.HarvestBatchTestConfiguration;
import org.springframework.batch.core.job.JobExecution;
import org.springframework.batch.core.job.parameters.JobParameter;
import org.springframework.batch.core.job.parameters.JobParameters;
import org.springframework.batch.core.step.StepExecution;
import org.springframework.batch.core.configuration.JobRegistry;
import org.springframework.batch.core.launch.JobLauncher;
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

	@Autowired
	private DataManagementSupport data;

	@Autowired
	private EntityManagerFactory entityManagerFactory;

	@BeforeEach
	public void setUp() {
		data.clear();
		var source = data.createSource("test-calc", "http://test.org", "test");
		var order = data.createTaxon("Rosales", "order-1", null, null, null, source);
		order.setTaxonRank(Rank.ORDER);
		order.setTaxonomicStatus(TaxonomicStatus.Accepted);
		var family = data.createTaxon("Rosaceae", "family-1", order, null, null, source);
		family.setTaxonRank(Rank.FAMILY);
		family.setTaxonomicStatus(TaxonomicStatus.Accepted);
		var species = data.createTaxon("Rosa canina", "species-1", family, null, null, source);
		species.setTaxonRank(Rank.SPECIES);
		species.setTaxonomicStatus(TaxonomicStatus.Accepted);
		data.save();
	}

	@AfterEach
	public void tearDown() {
		data.clear();
	}

	/**
	 * Runs the derived properties job and checks derived fields on seeded taxa.
	 */
	@Test
	public final void testCalculateDerivedProperties() throws Exception {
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

		try (var entityManager = entityManagerFactory.createEntityManager()) {
			var family = entityManager.createQuery(
					"from Taxon t where t.identifier = :identifier", Taxon.class)
					.setParameter("identifier", "family-1").getSingleResult();
			assertEquals("Rosaceae", family.getFamily(), "Family rank should set the family field");
			assertEquals("Rosales", family.getOrder(), "Family should derive its order from its parent");

			var species = entityManager.createQuery(
					"from Taxon t where t.identifier = :identifier", Taxon.class)
					.setParameter("identifier", "species-1").getSingleResult();
			assertEquals("Rosaceae", species.getFamily(), "Species should derive its family from its parent");
			assertEquals("Rosales", species.getOrder(), "Species should derive its order from its ancestor");
		}
	}
}
