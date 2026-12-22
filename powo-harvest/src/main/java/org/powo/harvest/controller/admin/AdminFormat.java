package org.powo.harvest.controller.admin;

import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

import org.joda.time.DateTime;

/**
 * Formats run times for the admin pages.
 */
final class AdminFormat {

	private static final DateTimeFormatter DATE_FORMAT =
			DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss").withZone(ZoneId.systemDefault());

	private AdminFormat() {
	}

	static String date(final DateTime value) {
		if (value == null) {
			return "";
		}
		return DATE_FORMAT.format(Instant.ofEpochMilli(value.getMillis()));
	}

	static String duration(final DateTime value) {
		if (value == null) {
			return "";
		}
		var duration = Duration.ofMillis(value.getMillis());
		var seconds = duration.toSeconds();
		return String.format("%02d:%02d:%02d", seconds / 3600, (seconds % 3600) / 60, seconds % 60);
	}
}
