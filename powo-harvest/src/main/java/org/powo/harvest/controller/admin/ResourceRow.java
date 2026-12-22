package org.powo.harvest.controller.admin;

import java.util.stream.Collectors;

import org.powo.api.job.JobExecutionInfo;
import org.powo.model.constants.TaxonMode;
import org.powo.model.registry.Resource;

/**
 * One resource row in the admin resource lists.
 */
public record ResourceRow(Resource resource, int runOrder, JobExecutionInfo lastRun) {

	public String taxonModeLabel() {
		var mode = resource.getTaxonMode() == null ? TaxonMode.NONE : resource.getTaxonMode();
		return switch (mode) {
			case NAMES -> "Import names";
			case TAXONOMY -> "Import taxonomy";
			case NONE -> "Content only";
		};
	}

	public String skippedLabel() {
		var skipped = resource.getSkippedContentTypes();
		if (skipped == null || skipped.isEmpty()) {
			return "None";
		}
		return skipped.stream().sorted().map(Enum::name).collect(Collectors.joining(", "));
	}

	public String organisationTitle() {
		return resource.getOrganisation() == null ? "" : resource.getOrganisation().getTitle();
	}

	public String organisationIdentifier() {
		return resource.getOrganisation() == null ? "" : resource.getOrganisation().getIdentifier();
	}

	public String lastRunStatus() {
		if (lastRun == null) {
			return "Never";
		}
		return lastRun.getStatus() == null ? "" : lastRun.getStatus().name();
	}

	public String lastRunStarted() {
		return lastRun == null ? "" : AdminFormat.date(lastRun.getStartTime());
	}

	public String lastRunDuration() {
		return lastRun == null ? "" : AdminFormat.duration(lastRun.getDuration());
	}
}
