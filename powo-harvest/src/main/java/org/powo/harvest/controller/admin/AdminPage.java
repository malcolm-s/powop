package org.powo.harvest.controller.admin;

/**
 * Common data for the server-rendered admin layout.
 */
public record AdminPage(
		String title,
		String active,
		String contextPath,
		boolean running,
		String csrfParameterName,
		String csrfToken,
		String message,
		String error) {
}
