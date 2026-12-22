package org.powo.harvest.controller.admin;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.LinkedHashSet;
import java.util.Set;

import org.joda.time.DateTime;
import org.junit.jupiter.api.Test;
import org.powo.api.job.JobExecutionInfo;
import org.powo.model.constants.ContentType;
import org.powo.model.constants.TaxonMode;
import org.powo.model.registry.Organisation;
import org.powo.model.registry.Resource;
import org.springframework.batch.core.BatchStatus;

class AdminViewTest {

	@Test
	void formatsDatesDurationsAndNulls() {
		assertEquals("", AdminFormat.date(null));
		assertEquals("", AdminFormat.duration(null));
		var date = AdminFormat.date(new DateTime(0));
		assertEquals(19, date.length());
		assertEquals("01:02:03", AdminFormat.duration(new DateTime(3723000L)));
		assertEquals("00:00:00", AdminFormat.duration(new DateTime(0)));
	}

	@Test
	void resourceRowLabelsAndLastRun() {
		var organisation = Organisation.builder().title("Org").abbreviation("O").build();
		organisation.setIdentifier("org");
		var resource = new Resource();
		resource.setIdentifier("res");
		resource.setTitle("Resource");
		resource.setUri("https://example.org/res.zip");
		resource.setOrganisation(organisation);
		resource.setTaxonMode(TaxonMode.TAXONOMY);
		resource.setSkippedContentTypes(new LinkedHashSet<>(Set.of(ContentType.Reference, ContentType.Image)));

		var run = completedRun("ReIndex", "res", BatchStatus.COMPLETED, "COMPLETED", 1000L, 3723000L);
		var row = new ResourceRow(resource, 2, run);

		assertEquals("res", resource.getIdentifier());
		assertEquals("Import taxonomy", row.taxonModeLabel());
		assertEquals("Image, Reference", row.skippedLabel());
		assertEquals("Org", row.organisationTitle());
		assertEquals("org", row.organisationIdentifier());
		assertEquals("COMPLETED", row.lastRunStatus());
		assertEquals("01:02:03", row.lastRunDuration());
		assertEquals(19, row.lastRunStarted().length());

		var empty = new ResourceRow(resource, 1, null);
		assertEquals("Never", empty.lastRunStatus());
		assertEquals("", empty.lastRunStarted());
		assertEquals("", empty.lastRunDuration());

		resource.setSkippedContentTypes(null);
		assertEquals("None", new ResourceRow(resource, 1, null).skippedLabel());
		resource.setOrganisation(null);
		var orphan = new ResourceRow(resource, 1, null);
		assertEquals("", orphan.organisationTitle());
		assertEquals("", orphan.organisationIdentifier());
	}

	@Test
	void resourceRowHandlesNamesAndContentOnlyModes() {
		var resource = new Resource();
		resource.setIdentifier("res");
		resource.setTaxonMode(TaxonMode.NAMES);
		assertEquals("Import names", new ResourceRow(resource, 1, null).taxonModeLabel());
		resource.setTaxonMode(TaxonMode.NONE);
		assertEquals("Content only", new ResourceRow(resource, 1, null).taxonModeLabel());
		resource.setTaxonMode(null);
		assertEquals("Content only", new ResourceRow(resource, 1, null).taxonModeLabel());
	}

	@Test
	void runRowStatusAndExitCode() {
		var failed = completedRun("ReIndex", "res", BatchStatus.FAILED, "FAILED", 0L, 1000L);
		var row = new RunRow(failed, "started", "00:00:01");
		assertEquals("ReIndex", row.job());
		assertEquals("res", row.resource());
		assertEquals("FAILED", row.status());
		assertEquals("FAILED", row.exitCode());
		assertEquals("boom", row.exitDescription());
		assertTrue(row.failed());
		assertFalse(row.completed());
		assertEquals("started", row.started());
		assertEquals("00:00:01", row.duration());

		var completed = completedRun("ReIndex", null, BatchStatus.COMPLETED, "COMPLETED", 0L, null);
		completed.setStatus(null);
		completed.setExitCode(null);
		completed.setExitDescription(null);
		completed.setJob(null);
		var empty = new RunRow(completed, "", "");
		assertEquals("", empty.job());
		assertEquals("", empty.resource());
		assertEquals("", empty.status());
		assertEquals("", empty.exitCode());
		assertEquals("", empty.exitDescription());
		assertFalse(empty.failed());
		assertFalse(empty.completed());
	}

	private static JobExecutionInfo completedRun(
			final String job,
			final String resource,
			final BatchStatus status,
			final String exitCode,
			final long startMillis,
			final Long durationMillis) {
		var info = new JobExecutionInfo();
		info.setJob(job);
		info.setResource(resource);
		info.setStatus(status);
		info.setExitCode(exitCode);
		info.setExitDescription("boom");
		info.setStartTime(new DateTime(startMillis));
		if (durationMillis != null) {
			info.setDuration(new DateTime(durationMillis));
		}
		return info;
	}
}
