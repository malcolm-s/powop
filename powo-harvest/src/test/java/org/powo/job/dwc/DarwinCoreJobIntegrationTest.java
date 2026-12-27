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
package org.powo.job.dwc;

import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;

import org.joda.time.DateTime;
import org.joda.time.Period;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.powo.api.job.JobExecutionException;
import org.powo.api.job.JobLauncher;
import org.powo.factories.JobRequestFactory;
import org.powo.model.constants.TaxonMode;
import org.powo.model.constants.TaxonomicStatus;
import org.powo.model.registry.Organisation;
import org.powo.model.registry.Resource;
import org.powo.persistence.repository.TaxonRepository;
import org.powo.test.DataManagementSupport;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.powo.harvest.boot.HarvestTestConfiguration;
import org.springframework.batch.core.BatchStatus;
import org.springframework.batch.core.job.JobInstance;
import org.springframework.batch.core.repository.explore.JobExplorer;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.annotation.DirtiesContext.ClassMode;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;

import com.github.tomakehurst.wiremock.junit5.WireMockExtension;

@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = HarvestTestConfiguration.class)
@DirtiesContext(classMode = ClassMode.AFTER_CLASS)
public class DarwinCoreJobIntegrationTest {

	private Logger logger = LoggerFactory.getLogger(DarwinCoreJobIntegrationTest.class);

	private static final int mockHttpPort = 8088;
	private final String mockHttpUrl = "http://localhost:" + mockHttpPort;

	@RegisterExtension
	static WireMockExtension wireMock = WireMockExtension.newInstance()
			.options(wireMockConfig().port(mockHttpPort))
			.configureStaticDsl(true)
			.build();

	@Autowired
	private JobLauncher jobLauncher;

	@Autowired
	private TaxonRepository taxonRepository;

	@Autowired
	private DataManagementSupport data;

	@Autowired
	private JobExplorer jobExplorer;

	@Autowired
	private JdbcTemplate jdbc;

	private Organisation backbone;
	private Organisation imgOrg;
	private Organisation descOrg;

	private Resource names;
	private Resource taxa;
	private Resource images;
	private Resource descriptions;

	private static final String[] sampleArchives = {
			"/sample-descriptions.zip",
			"/sample-images.zip",
			"/sample-names.zip",
			"/sample-taxonomy.zip"};

	@BeforeEach
	public void setUp() throws Exception {
		var spoolDirectory = new File("target/spool");
		spoolDirectory.mkdirs();
		spoolDirectory.deleteOnExit();

		for(var archive : sampleArchives) {
			stubFor(get(urlEqualTo(archive))
					.willReturn(aResponse()
							.withStatus(200)
							.withBodyFile(archive.substring(1))));
		}

		backbone = data.createSource("test", "http://test.org", "test");
		imgOrg = data.createSource("img", "http://test.org", "img");
		descOrg = data.createSource("desc", "http://test.org", "desc");

		names = data.createResource(backbone, "names", mockHttpUrl + "/sample-names.zip");
		names.setTaxonMode(TaxonMode.NAMES);
		taxa = data.createResource(backbone, "taxa", mockHttpUrl + "/sample-taxonomy.zip");
		taxa.setTaxonMode(TaxonMode.TAXONOMY);
		images = data.createResource(imgOrg, "images", mockHttpUrl + "/sample-images.zip");
		images.setTaxonMode(TaxonMode.NONE);
		descriptions = data.createResource(descOrg, "descriptions", mockHttpUrl + "/sample-descriptions.zip");
		descriptions.setTaxonMode(TaxonMode.NONE);

		data.save();
	}

	@AfterEach
	public void tearDown() throws Exception {
		data.clear();
	}

	@Test
	public final void testHarvesting() throws JobExecutionException, Exception {
		// Harvest names first
		jobLauncher.launch(JobRequestFactory.harvest(names));
		assertTrue(harvestSuccessful(names), "Names didn't harvest successfully");

		var name = taxonRepository.findByIdentifier("urn:lsid:ipni.org:names:28572-1").orElse(null);
		assertNotNull(name, "Name harvest did not save the taxon");
		assertEquals("Aa", name.getScientificName());
		assertTrue(jdbc.queryForObject("select count(*) from taxon_organisation", Integer.class) > 0);

		// ... then taxonomy. It has to be done in order
		jobLauncher.launch(JobRequestFactory.harvest(taxa));
		assertTrue(harvestSuccessful(taxa), "Taxa didn't harvest successfully");

		var taxon = taxonRepository.findByIdentifier("urn:lsid:ipni.org:names:28572-1").orElse(null);
		assertNotNull(taxon, "Taxonomy harvest did not keep the taxon");
		assertEquals(TaxonomicStatus.Accepted, taxon.getTaxonomicStatus());
		assertEquals("Orchidaceae", taxon.getFamily());
		assertEquals(3, jdbc.queryForObject("select count(*) from taxon_reference", Integer.class));

		jobLauncher.launch(JobRequestFactory.harvest(images));
		assertTrue(harvestSuccessful(images), "Images didn't harvest successfully");

		jobLauncher.launch(JobRequestFactory.harvest(descriptions));
		assertTrue(harvestSuccessful(descriptions), "Descriptions didn't harvest successfully");
	}

	private boolean harvestSuccessful(Resource resource) {
		var start = DateTime.now();

		while(new Period(start, DateTime.now()).getSeconds() < 20) {
			for (JobInstance instance : jobExplorer.getJobInstances(JobRequestFactory.HARVEST_JOB, 0, 100)) {
				for (var execution : jobExplorer.getJobExecutions(instance)) {
					if (!resource.getIdentifier().equals(
							execution.getJobParameters().getString("resource.identifier"))) {
						continue;
					}
					if (BatchStatus.COMPLETED.equals(execution.getStatus())) {
						logger.info("Successfully completed harvest of {}", resource.getIdentifier());
						return true;
					}
					if (BatchStatus.FAILED.equals(execution.getStatus())
							|| BatchStatus.ABANDONED.equals(execution.getStatus())) {
						return false;
					}
				}
			}

			try {
				Thread.sleep(1000);
			} catch (InterruptedException e) {
				e.printStackTrace();
			}
		}

		return false;
	}
}
