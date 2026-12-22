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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.nio.file.Files;
import java.util.Collection;
import java.util.HashMap;
import java.util.UUID;

import org.apache.solr.client.solrj.SolrClient;
import org.gbif.dwc.terms.DwcTerm;
import org.gbif.dwc.terms.Term;
import org.gbif.ecat.voc.Rank;
import jakarta.persistence.EntityManagerFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.extension.ExtendWith;
import org.powo.api.job.DarwinCorePropertyMap;
import org.powo.model.Taxon;
import org.powo.model.constants.TaxonomicStatus;
import org.powo.test.DataManagementSupport;
import org.powo.persistence.hibernate.SolrIndexingInterceptor;
import org.powo.harvest.boot.HarvestBatchTestConfiguration;
import org.springframework.batch.core.ExitStatus;
import org.springframework.batch.core.job.JobExecution;
import org.springframework.batch.core.job.parameters.JobParameter;
import org.springframework.batch.core.job.parameters.JobParameters;
import org.springframework.batch.core.configuration.JobRegistry;
import org.springframework.batch.core.launch.JobLauncher;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.annotation.DirtiesContext.ClassMode;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.junit.jupiter.SpringExtension;

@Tag("solr")
@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = HarvestBatchTestConfiguration.class)
@TestPropertySource(properties = "harvester.output.directory=target/output/")
@DirtiesContext(classMode = ClassMode.AFTER_CLASS)
public class FlatFileCreatorIntegrationTest {

	@Autowired
	private JobRegistry jobRegistry;

	@Autowired
	@Qualifier("syncJobLauncher")
	private JobLauncher jobLauncher;

	@Autowired
	private EntityManagerFactory entityManagerFactory;

	@Autowired SolrClient solrServer;

	@Autowired SolrIndexingInterceptor solrIndexingInterceptor;

	@Autowired
	private DataManagementSupport data;

	/**
	 * @throws java.lang.Exception
	 */
	@BeforeEach
	public void setUp() throws Exception {
		new File("target/output").mkdirs();
		data.clear();
		solrServer.deleteByQuery("*:*");
		solrServer.commit(true, true);

		var source = data.createSource("test", "http://test.org", "test");
		var araceae = data.createTaxon("Araceae", "araceae-1", null, null, "Araceae", source);
		araceae.setTaxonRank(Rank.FAMILY);
		araceae.setTaxonomicStatus(TaxonomicStatus.Accepted);
		araceae.setLicense("CC BY 4.0");
		var rosaceae = data.createTaxon("Rosa canina", "rosa-1", null, null, "Rosaceae", source);
		rosaceae.setTaxonRank(Rank.SPECIES);
		rosaceae.setTaxonomicStatus(TaxonomicStatus.Accepted);
		rosaceae.setLicense("CC BY 4.0");
		data.save();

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
	}

	@AfterEach
	public void tearDown() throws Exception {
		data.clear();
		solrServer.deleteByQuery("*:*");
		solrServer.commit(true, true);
	}

	/**
	 * @throws Exception
	 */
	@Test
	public void testWriteTaxonFile() throws Exception {
		var parameters = new HashMap<String, JobParameter<?>>();
		parameters.put("download.query", new JobParameter<>("download.query", "", String.class));
		parameters.put("download.selectedFacets", new JobParameter<>("download.selectedFacets", "taxon.family_s_lower=Araceae", String.class));
		parameters.put("download.taxon", new JobParameter<>("download.taxon", toParameter(DarwinCorePropertyMap.getConceptTerms(DwcTerm.Taxon)), String.class));
		parameters.put("download.sort", new JobParameter<>("download.sort", "searchable.label_sort_asc", String.class));
		parameters.put("download.file", new JobParameter<>("download.file", UUID.randomUUID().toString() + ".txt", String.class));
		parameters.put("download.limit", new JobParameter<>("download.limit", Integer.toString(Integer.MAX_VALUE), String.class));
		parameters.put("download.fieldsTerminatedBy", new JobParameter<>("download.fieldsTerminatedBy", "\t", String.class));
		parameters.put("download.fieldsEnclosedBy", new JobParameter<>("download.fieldsEnclosedBy", "\"", String.class));
		parameters.put("download.format", new JobParameter<>("download.format", "taxon", String.class));

		var jobParameters = new JobParameters(java.util.Set.copyOf(parameters.values()));
		var archiveCreatorJob = jobRegistry.getJob("FlatFileCreation");
		assertNotNull(archiveCreatorJob, "flatFileCreatorJob must exist");
		JobExecution jobExecution = jobLauncher.run(archiveCreatorJob,
				jobParameters);

		
		assertEquals(ExitStatus.COMPLETED, jobExecution.getExitStatus(), "The Job should be sucessful");
		var outputFile = new File("target/output", jobParameters.getString("download.file"));
		assertTrue(outputFile.exists(), "The output file should exist");
		var lines = Files.readAllLines(outputFile.toPath());
		assertTrue(lines.size() >= 2, "The output file should contain a header and a data row");
		assertTrue(lines.stream().anyMatch(line -> line.contains("Araceae")),
				"The output file should contain the seeded Araceae taxon");
		assertTrue(lines.stream().noneMatch(line -> line.contains("Rosa canina")),
				"The output file should not contain a taxon from another family");
	}

	private String toParameter(Collection<Term> terms) {

		StringBuffer stringBuffer = new StringBuffer();
		if (terms != null && !terms.isEmpty()) {
			boolean isFirst = true;
			for (Term term : terms) {
				if(!isFirst) {
					stringBuffer.append(",");
				} else {
					isFirst = false;
				}
				stringBuffer.append(term.simpleName());
			}
		}
		return stringBuffer.toString();
	}
}
