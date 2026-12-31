package org.powo.portal.view;

import org.powo.portal.search.SearchForm;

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
		boolean showAdvancedSearch,
		String initialize,
		SearchForm search) {

	public PortalPage(String title, String siteId, String siteTitle, String favicon, PortalAssets assets) {
		this(title, siteId, siteTitle, favicon, assets,
				"s-page--home s-theme-home", "", null, null, null, "", true, true, "static", SearchForm.empty());
	}

	public PortalPage withSearch(SearchForm form) {
		return new PortalPage(title, siteId, siteTitle, favicon, assets, pageClass, bodyClass, description,
				ogImage, ogUrl, wrapperId, withSearchBox, showAdvancedSearch, initialize, form);
	}

	public PortalPage withoutHeaderAdvancedSearch() {
		return new PortalPage(title, siteId, siteTitle, favicon, assets, pageClass, bodyClass, description,
				ogImage, ogUrl, wrapperId, withSearchBox, false, initialize, search);
	}
}
