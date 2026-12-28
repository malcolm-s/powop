package org.powo.portal.controller;

import static org.easymock.EasyMock.anyInt;
import static org.easymock.EasyMock.anyObject;
import static org.easymock.EasyMock.createMock;
import static org.easymock.EasyMock.eq;
import static org.easymock.EasyMock.expect;
import static org.easymock.EasyMock.replay;
import static org.easymock.EasyMock.verify;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Locale;

import org.junit.jupiter.api.Test;
import org.powo.model.solr.DefaultQueryOption;
import org.powo.persistence.solr.PowoDefaultQuery;
import org.powo.portal.service.BrowseService;
import org.powo.portal.service.PortalLayoutService;
import org.powo.portal.view.BrowseLink;
import org.powo.portal.view.BrowsePage;
import org.powo.portal.view.BrowseRank;
import org.powo.portal.view.PortalAssets;
import org.powo.portal.view.PortalPage;
import org.powo.site.Site;
import org.springframework.context.MessageSource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.servlet.view.InternalResourceViewResolver;

import gg.jte.ContentType;
import gg.jte.TemplateEngine;
import gg.jte.springframework.boot.autoconfigure.JteProperties;
import gg.jte.springframework.boot.autoconfigure.JteViewResolver;

class BrowseControllerTest {

	private static final String FAMILY_TITLE = "Browse families | Plants of the World Online | Kew Science";
	private static final String GENUS_TITLE = "Browse genera | Plants of the World Online | Kew Science";

	private static PortalPage layoutPage(final String title) {
		return new PortalPage(
				title,
				"powo",
				"Plants of the World Online",
				"powo-favicon.ico",
				new PortalAssets("<svg></svg>", "css/style.min.css", "js/all.min.js", "", ""));
	}

	private static MockMvc mvc(
			Site site,
			BrowseService browse,
			PortalLayoutService layout,
			MessageSource messages) {
		var engine = TemplateEngine.createPrecompiled(ContentType.Html);
		var properties = new JteProperties();
		properties.setTemplateSuffix(".jte");
		var resolver = new JteViewResolver(engine, properties);
		resolver.setOrder(0);
		resolver.setViewNames("portal/*");
		var redirectResolver = new InternalResourceViewResolver();
		redirectResolver.setOrder(1);
		return MockMvcBuilders.standaloneSetup(new BrowseController(site, browse, layout, messages))
				.setViewResolvers(resolver, redirectResolver)
				.build();
	}

	@Test
	void browsePageRendersFamiliesAndSidebar() throws Exception {
		var site = (Site) createMock(Site.class);
		var browse = (BrowseService) createMock(BrowseService.class);
		var layout = (PortalLayoutService) createMock(PortalLayoutService.class);
		var messages = (MessageSource) createMock(MessageSource.class);
		var locale = Locale.UK;
		expect(site.defaultQuery()).andReturn(new PowoDefaultQuery());
		expect(site.defaultLocale()).andReturn(locale);
		expect(messages.getMessage("site.browse.title", null, locale)).andReturn(FAMILY_TITLE);
		expect(layout.page(FAMILY_TITLE)).andReturn(layoutPage(FAMILY_TITLE));
		expect(browse.page(anyObject(DefaultQueryOption.class), eq(BrowseRank.FAMILY), anyInt()))
				.andReturn(new BrowsePage(List.of(
						new BrowseLink("Asteraceae", "/results?q=family%3AAsteraceae"),
						new BrowseLink("Poaceae", "/results?q=family%3APoaceae")), 1, 2, 120));
		replay(site, browse, layout, messages);

		var mvc = mvc(site, browse, layout, messages);

		mvc.perform(get("/browse"))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("<title>" + FAMILY_TITLE + "</title>")))
				.andExpect(content().string(containsString(
						"href=\"/browse\" class=\"browse-rank is-active\" aria-current=\"page\">Families</a>")))
				.andExpect(content().string(containsString("href=\"/browse/genus\" class=\"browse-rank\">Genera</a>")))
				.andExpect(content().string(containsString("<h1>Browse families</h1>")))
				.andExpect(content().string(containsString("Choose a family to see all its taxa.")))
				.andExpect(content().string(containsString("120 families")))
				.andExpect(content().string(containsString("href=\"/results?q=family%3AAsteraceae\"")))
				.andExpect(content().string(containsString(">Asteraceae</a>")))
				.andExpect(content().string(containsString("href=\"/browse?page=2\"")))
				.andExpect(content().string(containsString("Page 1 of 2")));
		verify(site, browse, layout, messages);
	}

	@Test
	void browseGenusPageRendersGeneraAndSidebar() throws Exception {
		var site = (Site) createMock(Site.class);
		var browse = (BrowseService) createMock(BrowseService.class);
		var layout = (PortalLayoutService) createMock(PortalLayoutService.class);
		var messages = (MessageSource) createMock(MessageSource.class);
		var locale = Locale.UK;
		expect(site.defaultQuery()).andReturn(new PowoDefaultQuery());
		expect(site.defaultLocale()).andReturn(locale);
		expect(messages.getMessage("site.browse.genus.title", null, locale)).andReturn(GENUS_TITLE);
		expect(layout.page(GENUS_TITLE)).andReturn(layoutPage(GENUS_TITLE));
		expect(browse.page(anyObject(DefaultQueryOption.class), eq(BrowseRank.GENUS), eq(2)))
				.andReturn(new BrowsePage(List.of(
						new BrowseLink("Carex", "/results?q=genus%3ACarex")), 2, 3, 120));
		replay(site, browse, layout, messages);

		var mvc = mvc(site, browse, layout, messages);

		mvc.perform(get("/browse/genus").param("page", "2"))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("<title>" + GENUS_TITLE + "</title>")))
				.andExpect(content().string(containsString("href=\"/browse\" class=\"browse-rank\">Families</a>")))
				.andExpect(content().string(containsString(
						"href=\"/browse/genus\" class=\"browse-rank is-active\" aria-current=\"page\">Genera</a>")))
				.andExpect(content().string(containsString("<h1>Browse genera</h1>")))
				.andExpect(content().string(containsString("Choose a genus to see all its taxa.")))
				.andExpect(content().string(containsString("120 genera")))
				.andExpect(content().string(containsString("href=\"/results?q=genus%3ACarex\"")))
				.andExpect(content().string(containsString(">Carex</a>")))
				.andExpect(content().string(containsString("href=\"/browse/genus?page=1\"")))
				.andExpect(content().string(containsString("href=\"/browse/genus?page=3\"")))
				.andExpect(content().string(containsString("Page 2 of 3")));
		verify(site, browse, layout, messages);
	}

	@Test
	void browsePageShowsEmptyState() throws Exception {
		var site = (Site) createMock(Site.class);
		var browse = (BrowseService) createMock(BrowseService.class);
		var layout = (PortalLayoutService) createMock(PortalLayoutService.class);
		var messages = (MessageSource) createMock(MessageSource.class);
		var locale = Locale.UK;
		expect(site.defaultQuery()).andReturn(new PowoDefaultQuery());
		expect(site.defaultLocale()).andReturn(locale);
		expect(messages.getMessage("site.browse.title", null, locale)).andReturn(FAMILY_TITLE);
		expect(layout.page(FAMILY_TITLE)).andReturn(layoutPage(FAMILY_TITLE));
		expect(browse.page(anyObject(DefaultQueryOption.class), eq(BrowseRank.FAMILY), anyInt()))
				.andReturn(new BrowsePage(List.of(), 1, 0, 0));
		replay(site, browse, layout, messages);

		var mvc = mvc(site, browse, layout, messages);

		mvc.perform(get("/browse"))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("<h1>Browse families</h1>")))
				.andExpect(content().string(containsString("No families found.")))
				.andExpect(content().string(not(containsString("browse-pagination"))));
		verify(site, browse, layout, messages);
	}

	@Test
	void browseGenusPageShowsEmptyState() throws Exception {
		var site = (Site) createMock(Site.class);
		var browse = (BrowseService) createMock(BrowseService.class);
		var layout = (PortalLayoutService) createMock(PortalLayoutService.class);
		var messages = (MessageSource) createMock(MessageSource.class);
		var locale = Locale.UK;
		expect(site.defaultQuery()).andReturn(new PowoDefaultQuery());
		expect(site.defaultLocale()).andReturn(locale);
		expect(messages.getMessage("site.browse.genus.title", null, locale)).andReturn(GENUS_TITLE);
		expect(layout.page(GENUS_TITLE)).andReturn(layoutPage(GENUS_TITLE));
		expect(browse.page(anyObject(DefaultQueryOption.class), eq(BrowseRank.GENUS), anyInt()))
				.andReturn(new BrowsePage(List.of(), 1, 0, 0));
		replay(site, browse, layout, messages);

		var mvc = mvc(site, browse, layout, messages);

		mvc.perform(get("/browse/genus"))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("<h1>Browse genera</h1>")))
				.andExpect(content().string(containsString("No genera found.")))
				.andExpect(content().string(not(containsString("browse-pagination"))));
		verify(site, browse, layout, messages);
	}

	@Test
	void browsePageRedirectsPastLastPage() throws Exception {
		var site = (Site) createMock(Site.class);
		var browse = (BrowseService) createMock(BrowseService.class);
		var layout = (PortalLayoutService) createMock(PortalLayoutService.class);
		var messages = (MessageSource) createMock(MessageSource.class);
		expect(site.defaultQuery()).andReturn(new PowoDefaultQuery());
		expect(browse.page(anyObject(DefaultQueryOption.class), eq(BrowseRank.FAMILY), anyInt()))
				.andReturn(new BrowsePage(List.of(), 99, 3, 120));
		replay(site, browse, layout, messages);

		var mvc = mvc(site, browse, layout, messages);

		mvc.perform(get("/browse").param("page", "99"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/browse?page=3"));
		verify(site, browse, layout, messages);
	}

	@Test
	void browseGenusPageRedirectsPastLastPage() throws Exception {
		var site = (Site) createMock(Site.class);
		var browse = (BrowseService) createMock(BrowseService.class);
		var layout = (PortalLayoutService) createMock(PortalLayoutService.class);
		var messages = (MessageSource) createMock(MessageSource.class);
		expect(site.defaultQuery()).andReturn(new PowoDefaultQuery());
		expect(browse.page(anyObject(DefaultQueryOption.class), eq(BrowseRank.GENUS), anyInt()))
				.andReturn(new BrowsePage(List.of(), 99, 3, 120));
		replay(site, browse, layout, messages);

		var mvc = mvc(site, browse, layout, messages);

		mvc.perform(get("/browse/genus").param("page", "99"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/browse/genus?page=3"));
		verify(site, browse, layout, messages);
	}
}
