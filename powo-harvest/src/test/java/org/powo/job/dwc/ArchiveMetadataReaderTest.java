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

import static org.hamcrest.Matchers.hasItemInArray;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.hamcrest.MatcherAssert.assertThat;

import org.junit.jupiter.api.Test;
import org.powo.job.dwc.read.ArchiveMetadataReader;
import org.powo.model.registry.Organisation;
import org.springframework.batch.core.job.JobExecution;
import org.springframework.batch.core.job.JobInstance;
import org.springframework.batch.core.job.parameters.JobParameters;
import org.springframework.batch.core.step.StepExecution;
import org.springframework.batch.infrastructure.item.ExecutionContext;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;

public class ArchiveMetadataReaderTest {

	private Resource content = new ClassPathResource("/__files/dwc");

	private ArchiveMetadataReader archiveMetadataReader = new ArchiveMetadataReader(null, null);

	/**
	 * @throws Exception if there is a problem accessing the file
	 */
	@Test
	public final void testReadMetadata() throws Exception {
		Organisation source = new Organisation();
		source.setIdentifier("CATE-Araceae");
		ExecutionContext executionContext = new ExecutionContext();

		var jobExecution = new JobExecution(0L, new JobInstance(0L, "testjob"), new JobParameters());
		jobExecution.setExecutionContext(executionContext);

		archiveMetadataReader.beforeStep(new StepExecution("test", jobExecution));
		archiveMetadataReader.readMetadata(content.getFile().getAbsolutePath(), "test", "false");

		assertNotNull(executionContext.getString("dwca.core.file"), "core file must be present");
		assertEquals("\t", executionContext.getString("dwca.core.fieldsTerminatedBy"), "fieldsTerminatedBy must be present");
		assertEquals("UTF-8", executionContext.getString("dwca.core.encoding"), "encoding must be present");
		assertEquals(0, executionContext.getInt("dwca.core.ignoreHeaderLines"), "ignoreHeaderLines must be present");
		assertNotNull(executionContext.get("dwca.core.fieldNames"), "field names must be present");
		String[] actualCoreFieldNames = (String[]) executionContext.get("dwca.core.fieldNames");
		String[] expectedCoreFieldNames = new String[]{
				"http://rs.tdwg.org/dwc/terms/taxonID",
				"http://rs.tdwg.org/dwc/terms/scientificName",
				"http://rs.tdwg.org/dwc/terms/scientificNameID",
				"http://rs.tdwg.org/dwc/terms/scientificNameAuthorship",
				"http://rs.tdwg.org/dwc/terms/taxonRank",
				"http://rs.tdwg.org/dwc/terms/taxonomicStatus",
				"http://rs.tdwg.org/dwc/terms/parentNameUsageID",
				"http://rs.tdwg.org/dwc/terms/acceptedNameUsageID",
				"http://rs.tdwg.org/dwc/terms/genus",
				"http://rs.tdwg.org/dwc/terms/subgenus",
				"http://rs.tdwg.org/dwc/terms/specificEpithet",
				"http://rs.tdwg.org/dwc/terms/infraspecificEpithet",
				"http://purl.org/dc/terms/identifier",
				"http://purl.org/dc/terms/modified",
				"http://purl.org/dc/terms/source"
		};
		for (String expectedCoreFieldName : expectedCoreFieldNames) {
			assertThat(actualCoreFieldNames, hasItemInArray(expectedCoreFieldName));
		}
		assertNotNull(executionContext.getString("dwca.description.file"), "description file must be present");
		assertEquals("\t", executionContext.getString("dwca.description.fieldsTerminatedBy"), "fieldsTerminatedBy must be present");
		assertEquals("UTF-8", executionContext.getString("dwca.description.encoding"), "encoding must be present");
		assertEquals(0, executionContext.getInt("dwca.description.ignoreHeaderLines"), "ignoreHeaderLines must be present");
		assertNotNull(executionContext.get("dwca.description.fieldNames"), "field names must be present");

		String[] expectedDescriptionFieldNames = new String[] {
				"http://rs.tdwg.org/dwc/terms/taxonID",
				"http://purl.org/dc/terms/created",
				"http://purl.org/dc/terms/modified",
				"http://purl.org/dc/terms/description",
				"http://purl.org/dc/terms/type publication",
				"http://purl.org/dc/terms/references"
		};

		String[] actualDescriptionFieldNames = (String[]) executionContext.get("dwca.description.fieldNames");

		for (String expectedDescriptionFieldName : expectedDescriptionFieldNames) {
			assertThat(actualDescriptionFieldNames, hasItemInArray(expectedDescriptionFieldName));
		}

		assertNotNull(executionContext.getString("dwca.image.file"), "image file must be present");
		assertEquals("\t", executionContext.getString("dwca.image.fieldsTerminatedBy"), "fieldsTerminatedBy must be present");
		assertEquals("UTF-8", executionContext.getString("dwca.image.encoding"), "encoding must be present");
		assertEquals(0, executionContext.getInt("dwca.image.ignoreHeaderLines"), "ignoreHeaderLines must be present");
		assertNotNull(executionContext.get("dwca.image.fieldNames"), "field names must be present");

		String[] expectedImageFieldNames = new String[] {
				"http://rs.tdwg.org/dwc/terms/taxonID",
				"http://purl.org/dc/terms/created",
				"http://purl.org/dc/terms/modified",
				"http://purl.org/dc/terms/identifier",
				"http://purl.org/dc/terms/title"
		};

		String[] actualImageFieldNames = (String[]) executionContext.get("dwca.image.fieldNames");

		for (String expectedImageFieldName : expectedImageFieldNames) {
			assertThat(actualImageFieldNames, hasItemInArray(expectedImageFieldName));
		}

		assertNotNull(executionContext.getString("dwca.distribution.file"), "distribution file must be present");
		assertEquals("\t", executionContext.getString( "dwca.distribution.fieldsTerminatedBy"), "fieldsTerminatedBy must be present");
		assertEquals("UTF-8", executionContext.getString("dwca.distribution.encoding"), "encoding must be present");
		assertEquals(0, executionContext.getInt("dwca.distribution.ignoreHeaderLines"), "ignoreHeaderLines must be present");
		assertNotNull(executionContext.get("dwca.distribution.fieldNames"), "field names must be present");

		String[] expectedDistributionFieldNames = new String[] {
				"http://rs.tdwg.org/dwc/terms/taxonID",
				"http://purl.org/dc/terms/created",
				"http://purl.org/dc/terms/modified",
				"http://rs.tdwg.org/dwc/terms/occurrenceStatus present",
				"http://rs.tdwg.org/dwc/terms/locationID"
		};

		String[] actualDistributionFieldNames = (String[]) executionContext.get("dwca.distribution.fieldNames");

		for (String expectedDistributionFieldName : expectedDistributionFieldNames) {
			assertThat(actualDistributionFieldNames, hasItemInArray(expectedDistributionFieldName));
		}

		assertNotNull(executionContext.getString("dwca.reference.file"), "reference file must be present");
		assertEquals("\t", executionContext.getString("dwca.reference.fieldsTerminatedBy"), "fieldsTerminatedBy must be present");
		assertEquals("UTF-8", executionContext.getString("dwca.reference.encoding"), "encoding must be present");
		assertEquals(0, executionContext.getInt("dwca.reference.ignoreHeaderLines"), "ignoreHeaderLines must be present");
		assertNotNull(executionContext.get("dwca.reference.fieldNames"), "field names must be present");

		String[] expectedReferenceFieldNames = new String[] {
				"http://rs.tdwg.org/dwc/terms/taxonID",
				"http://purl.org/dc/terms/created",
				"http://purl.org/dc/terms/modified",
				"http://purl.org/dc/terms/identifier",
				"http://purl.org/dc/terms/title",
				"http://purl.org/dc/terms/type"
		};

		String[] actualReferenceFieldNames = (String[]) executionContext.get("dwca.reference.fieldNames");

		for (String expectedReferenceFieldName : expectedReferenceFieldNames) {
			assertThat(actualReferenceFieldNames, hasItemInArray(expectedReferenceFieldName));
		}
	}
}
