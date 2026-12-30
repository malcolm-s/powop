package org.powo.portal.view;

/**
 * Static assets and scripts for a server-rendered portal page.
 */
public record PortalAssets(
		String logoSvg,
		String stylesheetUrl,
		String scriptUrl,
		String headScripts,
		String bodyScript,
		String searchScriptUrl) {

	public PortalAssets(String logoSvg, String stylesheetUrl, String scriptUrl, String headScripts,
			String bodyScript) {
		this(logoSvg, stylesheetUrl, scriptUrl, headScripts, bodyScript, "js/autocomplete.js");
	}
}
