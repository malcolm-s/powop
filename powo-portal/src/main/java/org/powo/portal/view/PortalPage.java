package org.powo.portal.view;

/**
 * Common data for the server-rendered portal layout.
 */
public record PortalPage(
		String title,
		String siteId,
		String siteTitle,
		String favicon,
		PortalAssets assets) {
}
