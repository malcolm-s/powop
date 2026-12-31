package org.powo.portal.service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import org.powo.common.HtmlSanitizer;
import org.powo.model.Taxon;
import org.powo.portal.search.SearchForm;
import org.powo.portal.view.PortalAssets;
import org.powo.portal.view.PortalPage;
import org.powo.portal.view.TaxonImageSet;
import org.powo.portal.view.helpers.AnalyticsHelper;
import org.powo.portal.view.helpers.AssetHelper;
import org.powo.portal.view.helpers.OneTrustHelper;
import org.powo.portal.view.helpers.SeoHelper;
import org.powo.site.Site;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.MessageSource;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

@Service
public class PortalLayoutService {

	private static final Logger log = LoggerFactory.getLogger(PortalLayoutService.class);

	private final Site site;
	private final MessageSource messages;
	private final AssetHelper assets;
	private final OneTrustHelper oneTrust;
	private final AnalyticsHelper analytics;
	private final SeoHelper seo;

	public PortalLayoutService(
			@Qualifier("currentSite") Site site,
			MessageSource messages,
			AssetHelper assets,
			OneTrustHelper oneTrust,
			AnalyticsHelper analytics,
			SeoHelper seo) {
		this.site = site;
		this.messages = messages;
		this.assets = assets;
		this.oneTrust = oneTrust;
		this.analytics = analytics;
		this.seo = seo;
	}

	public PortalPage page(String title) {
		return page(title, new PageLayout("s-page--home s-theme-home", "", null, null, null, "", true, "static"));
	}

	public PortalPage indexPage(String title) {
		return page(title, new PageLayout("s-page--home s-search__fullpage", "", null, null, null, "", false, "static"));
	}

	public PortalPage resultsPage(String title) {
		return page(title, new PageLayout("s-page--home s-search__top", "", null, null, null, "", true, "static"));
	}

	public PortalPage errorPage(String title) {
		return page(title, new PageLayout("s-page--error s-theme-home", "", null, null, null, "", false, null));
	}

	public PortalPage taxonPage(String title, String bodyClass, Taxon taxon, String summary, TaxonImageSet imageSet) {
		var description = summary == null || summary.isBlank() ? null : HtmlSanitizer.strip(summary);
		var ogImage = imageSet != null && imageSet.getHeaderImage() != null
				? imageSet.getHeaderImage().getFullsizeUrl()
				: null;
		var ogUrl = site.canonicalUrl() + "/taxon/" + taxon.getIdentifier();
		return page(title, new PageLayout("s-page--taxon", bodyClass, description, ogImage, ogUrl,
				taxon.getIdentifier(), true, "taxon"));
	}

	private record PageLayout(String pageClass, String bodyClass, String description, String ogImage, String ogUrl,
			String wrapperId, boolean withSearchBox, String initialize) {
	}

	private PortalPage page(String title, PageLayout layout) {
		var headScripts = oneTrust.oneTrustScript().toString()
				+ analytics.gaTracking().toString()
				+ seo.seoNoIndexTag().toString();
		var pageAssets = new PortalAssets(
				logo(),
				assets.url("css/style.min.css").toString(),
				assets.url("js/all.min.js").toString(),
				headScripts,
				analytics.gaNoScript().toString(),
				assets.url("js/autocomplete.js").toString());
		var siteTitle = messages.getMessage("site.title", null, site.defaultLocale());
		return new PortalPage(title, site.siteId(), siteTitle, site.favicon(), pageAssets,
				layout.pageClass(), layout.bodyClass(), layout.description(), layout.ogImage(), layout.ogUrl(),
				layout.wrapperId(), layout.withSearchBox(), true, layout.initialize(), SearchForm.empty());
	}

	private String logo() {
		var resource = new ClassPathResource("portal/" + site.kewLogoPath());
		try (var input = resource.getInputStream()) {
			return new String(input.readAllBytes(), StandardCharsets.UTF_8);
		} catch (IOException e) {
			log.warn("Could not read site logo {}", site.kewLogoPath(), e);
			return "";
		}
	}
}
