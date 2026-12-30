package org.powo.portal.service;

import static org.easymock.EasyMock.createMock;
import static org.easymock.EasyMock.expect;
import static org.easymock.EasyMock.replay;
import static org.easymock.EasyMock.verify;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.util.Locale;

import org.junit.jupiter.api.Test;
import org.powo.portal.view.helpers.AnalyticsHelper;
import org.powo.portal.view.helpers.AssetHelper;
import org.powo.portal.view.helpers.OneTrustHelper;
import org.powo.portal.view.helpers.SeoHelper;
import org.powo.site.Site;
import org.springframework.context.MessageSource;

class PortalLayoutServiceTest {

	@Test
	void buildsSiteBrandingAssetsAndScripts() {
		var site = (Site) createMock(Site.class);
		var messages = (MessageSource) createMock(MessageSource.class);
		var locale = Locale.UK;
		expect(site.kewLogoPath()).andReturn("svg/kew-science-big-logo.svg");
		expect(site.defaultLocale()).andReturn(locale);
		expect(site.siteId()).andReturn("powo");
		expect(site.favicon()).andReturn("powo-favicon.ico");
		expect(messages.getMessage("site.title", null, locale)).andReturn("Plants of the World Online");
		replay(site, messages);
		var service = new PortalLayoutService(site, messages,
				new AssetHelper(false, Clock.systemDefaultZone()),
				new OneTrustHelper("dev", site),
				new AnalyticsHelper("GTM-TEST", "dev", site),
				new SeoHelper("dev", site));

		var page = service.page("Browse families");

		verify(site, messages);
		assertEquals("Browse families", page.title());
		assertEquals("powo", page.siteId());
		assertEquals("Plants of the World Online", page.siteTitle());
		assertEquals("powo-favicon.ico", page.favicon());
		assertTrue(page.assets().logoSvg().contains("<svg"));
		assertEquals("css/style-11659a4ba9.min.css", page.assets().stylesheetUrl());
		assertEquals("js/all-8891825da6.min.js", page.assets().scriptUrl());
		assertEquals("js/autocomplete.js", page.assets().searchScriptUrl());
		assertEquals("", page.assets().headScripts());
		assertEquals("", page.assets().bodyScript());
	}

	@Test
	void includesTrackingAndRobotsForUat() {
		var site = (Site) createMock(Site.class);
		var messages = (MessageSource) createMock(MessageSource.class);
		var locale = Locale.UK;
		expect(site.kewLogoPath()).andReturn("svg/kew-science-big-logo.svg");
		expect(site.oneTrustID()).andReturn("powo-id");
		expect(site.defaultLocale()).andReturn(locale);
		expect(site.siteId()).andReturn("powo");
		expect(site.favicon()).andReturn("powo-favicon.ico");
		expect(messages.getMessage("site.title", null, locale)).andReturn("Plants of the World Online");
		replay(site, messages);
		var service = new PortalLayoutService(site, messages,
				new AssetHelper(false, Clock.systemDefaultZone()),
				new OneTrustHelper("uat", site),
				new AnalyticsHelper("GTM-TEST", "uat", site),
				new SeoHelper("uat", site));

		var page = service.page("Browse families");

		verify(site, messages);
		assertTrue(page.assets().headScripts().contains("cdn.cookielaw.org"));
		assertTrue(page.assets().headScripts().contains("googletagmanager.com"));
		assertTrue(page.assets().headScripts().contains("noindex"));
		assertTrue(page.assets().bodyScript().contains("ns.html"));
	}
}
