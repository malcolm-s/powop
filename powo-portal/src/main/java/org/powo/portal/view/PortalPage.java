package org.powo.portal.view;

/**
 * Common data for the server-rendered portal layout.
 */
public record PortalPage(
		String title,
		String siteId,
		String siteTitle,
		String favicon,
		PortalAssets assets,
		String pageClass,
		String bodyClass,
		String description,
		String ogImage,
		String ogUrl,
		String wrapperId,
		boolean withSearchBox,
		String initialize) {

	public PortalPage(String title, String siteId, String siteTitle, String favicon, PortalAssets assets) {
		this(title, siteId, siteTitle, favicon, assets,
				"s-page--home s-theme-home", "", null, null, null, "", true, "static");
	}
}
