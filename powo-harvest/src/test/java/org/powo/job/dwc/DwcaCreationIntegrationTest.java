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
import java.io.FileInputStream;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.UUID;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import org.apache.solr.client.solrj.SolrClient;
import org.gbif.dwc.terms.DwcTerm;
import org.gbif.dwc.terms.GbifTerm;
import org.gbif.dwc.terms.Term;
import jakarta.persistence.EntityManagerFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.extension.ExtendWith;
import org.powo.api.job.DarwinCorePropertyMap;
import org.powo.api.job.ExtendedAcTerm;
import org.powo.model.Taxon;
import org.powo.persistence.hibernate.SolrIndexingInterceptor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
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
public class DwcaCreationIntegrationTest {

	Logger logger = LoggerFactory.getLogger(DwcaCreationIntegrationTest.class);

	@Autowired
	private JobRegistry jobRegistry;

	@Autowired
	@Qualifier("syncJobLauncher")
	private JobLauncher jobLauncher;

	@Autowired
	private EntityManagerFactory entityManagerFactory;

	@Autowired SolrClient solrServer;

	@Autowired SolrIndexingInterceptor solrIndexingInterceptor;

	@BeforeEach
	public void setUp() throws Exception {
		new File("target/output").mkdirs();
		solrServer.deleteByQuery("*:*");
		solrServer.commit(true, true);

		var entityManager = entityManagerFactory.createEntityManager();
		try {
			var tx = entityManager.getTransaction();
			tx.begin();
			var taxa = entityManager.createQuery("from Taxon as taxon", Taxon.class).getResultList();
			solrIndexingInterceptor.indexObjects(taxa);
			logger.info("Indexing " + taxa.size());
			tx.commit();
		} finally {
			entityManager.close();
		}
	}

	@Test
	public void testWriteSubsetArchive() throws Exception {
		var parameters = new HashMap<String, JobParameter<?>>();
		parameters.put("download.query", new JobParameter<>("download.query", "", String.class));
		parameters.put("download.selectedFacets", new JobParameter<>("download.selectedFacets", "taxon.family_ss=Araceae,base.class_s=org.powo.model.Taxon", String.class));
		parameters.put("download.taxon", new JobParameter<>("download.taxon", toParameter(DarwinCorePropertyMap.getConceptTerms(DwcTerm.Taxon)), String.class));
		parameters.put("download.description", new JobParameter<>("download.description", toParameter(DarwinCorePropertyMap.getConceptTerms(GbifTerm.Description)), String.class));
		parameters.put("download.image", new JobParameter<>("download.image", toParameter(DarwinCorePropertyMap.getConceptTerms(ExtendedAcTerm.Multimedia)), String.class));
		parameters.put("download.distribution", new JobParameter<>("download.distribution", toParameter(DarwinCorePropertyMap.getConceptTerms(GbifTerm.Distribution)), String.class));
		parameters.put("download.reference", new JobParameter<>("download.reference", toParameter(DarwinCorePropertyMap.getConceptTerms(GbifTerm.Reference)), String.class));
		parameters.put("download.sort", new JobParameter<>("download.sort", "searchable.label_sort_asc", String.class));
		parameters.put("download.limit", new JobParameter<>("download.limit", Integer.toString(Integer.MAX_VALUE), String.class));
		parameters.put("download.file", new JobParameter<>("download.file", UUID.randomUUID().toString(), String.class));
		parameters.put("download.fieldsEnclosedBy", new JobParameter<>("download.fieldsEnclosedBy", "\"", String.class));
		parameters.put("download.fieldsTerminatedBy", new JobParameter<>("download.fieldsTerminatedBy", "\t", String.class));

		var jobParameters = new JobParameters(java.util.Set.copyOf(parameters.values()));
		var archiveCreatorJob = jobRegistry.getJob("DarwinCoreArchiveCreation");
		assertNotNull(archiveCreatorJob, "archiveCreatorJob must exist");
		JobExecution jobExecution = jobLauncher.run(archiveCreatorJob, jobParameters);

		assertEquals(ExitStatus.COMPLETED, jobExecution.getExitStatus(), "The Job should be sucessful");
		File workingDirectory = new File("target/output");
		var outputFile = new File(workingDirectory, jobParameters.getString("download.file") + ".zip");
		assertTrue(outputFile.exists(), "There should be an output file");
		logger.info("Zip file created at " + outputFile.getAbsolutePath());

		List<ZipEntry> entries = new ArrayList<ZipEntry>();
		try (var zipStream = new ZipInputStream(new FileInputStream(outputFile))) {
			for (var e = zipStream.getNextEntry(); e != null; e = zipStream.getNextEntry()) {
				entries.add(e);
			}
		}
		assertEquals(7, entries.size(), "There should be 7 files");
	}

	@Test
	public void testWriteAllArchive() throws Exception {
		var parameters = new HashMap<String, JobParameter<?>>();

		parameters.put("download.query", new JobParameter<>("download.query", "", String.class));
		parameters.put("download.selectedFacets", new JobParameter<>("download.selectedFacets", "base.class_s=org.powo.model.Taxon", String.class));
		parameters.put("download.taxon", new JobParameter<>("download.taxon", toParameter(DarwinCorePropertyMap.getConceptTerms(DwcTerm.Taxon)), String.class));
		parameters.put("download.description", new JobParameter<>("download.description", toParameter(DarwinCorePropertyMap.getConceptTerms(GbifTerm.Description)), String.class));
		parameters.put("download.image", new JobParameter<>("download.image", toParameter(DarwinCorePropertyMap.getConceptTerms(ExtendedAcTerm.Multimedia)), String.class));
		parameters.put("download.distribution", new JobParameter<>("download.distribution", toParameter(DarwinCorePropertyMap.getConceptTerms(GbifTerm.Distribution)), String.class));
		parameters.put("download.reference", new JobParameter<>("download.reference", toParameter(DarwinCorePropertyMap.getConceptTerms(GbifTerm.Reference)), String.class));
		parameters.put("download.sort", new JobParameter<>("download.sort", "searchable.label_sort_asc", String.class));
		parameters.put("download.file", new JobParameter<>("download.file", UUID.randomUUID().toString(), String.class));
		parameters.put("download.limit", new JobParameter<>("download.limit", Integer.toString(Integer.MAX_VALUE), String.class));
		parameters.put("download.fieldsEnclosedBy", new JobParameter<>("download.fieldsEnclosedBy", "\"", String.class));
		parameters.put("download.fieldsTerminatedBy", new JobParameter<>("download.fieldsTerminatedBy", "\t", String.class));

		var jobParameters = new JobParameters(java.util.Set.copyOf(parameters.values()));
		var archiveCreatorJob = jobRegistry.getJob("DarwinCoreArchiveCreation");
		assertNotNull(archiveCreatorJob, "archiveCreatorJob must exist");
		JobExecution jobExecution = jobLauncher.run(archiveCreatorJob, jobParameters);

		assertEquals(ExitStatus.COMPLETED, jobExecution.getExitStatus(), "The Job should be sucessful");

		File workingDirectory = new File("target/output");
		var outputFile = new File(workingDirectory, jobParameters.getString("download.file") + ".zip");
		assertTrue(outputFile.exists(), "There should be an output file");
		logger.info("Zip file created at " + outputFile.getAbsolutePath());

		List<ZipEntry> entries = new ArrayList<ZipEntry>();
		try (var zipStream = new ZipInputStream(new FileInputStream(outputFile))) {
			for (var e = zipStream.getNextEntry(); e != null; e = zipStream.getNextEntry()) {
				entries.add(e);
			}
		}
		assertEquals(7, entries.size(), "There should be 7 files");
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
				stringBuffer.append(term.qualifiedName());
			}
		}
		return stringBuffer.toString();
	}
}
