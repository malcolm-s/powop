package org.powo.portal.controller;

import static org.easymock.EasyMock.anyInt;
import static org.easymock.EasyMock.anyObject;
import static org.easymock.EasyMock.createMock;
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
import org.powo.portal.service.FamilyBrowseService;
import org.powo.portal.service.PortalLayoutService;
import org.powo.portal.view.FamilyLink;
import org.powo.portal.view.FamilyPage;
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

	private static final String TITLE = "Browse families | Plants of the World Online | Kew Science";

	private static PortalPage layoutPage() {
		return new PortalPage(
				TITLE,
				"powo",
				"Plants of the World Online",
				"powo-favicon.ico",
				new PortalAssets("<svg></svg>", "css/style.min.css", "js/all.min.js", "", ""));
	}

	private static MockMvc mvc(
			Site site,
			FamilyBrowseService families,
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
		return MockMvcBuilders.standaloneSetup(new BrowseController(site, families, layout, messages))
				.setViewResolvers(resolver, redirectResolver)
				.build();
	}

	@Test
	void browsePageRendersFamiliesAndPaginationLinks() throws Exception {
		var site = (Site) createMock(Site.class);
		var families = (FamilyBrowseService) createMock(FamilyBrowseService.class);
		var layout = (PortalLayoutService) createMock(PortalLayoutService.class);
		var messages = (MessageSource) createMock(MessageSource.class);
		var locale = Locale.UK;
		expect(site.defaultQuery()).andReturn(new PowoDefaultQuery());
		expect(site.defaultLocale()).andReturn(locale);
		expect(messages.getMessage("site.browse.title", null, locale)).andReturn(TITLE);
		expect(layout.page(TITLE)).andReturn(layoutPage());
		expect(families.page(anyObject(DefaultQueryOption.class), anyInt()))
				.andReturn(new FamilyPage(List.of(
						new FamilyLink("Asteraceae", "/results?q=family%3AAsteraceae"),
						new FamilyLink("Poaceae", "/results?q=family%3APoaceae")), 1, 2, 120));
		replay(site, families, layout, messages);

		var mvc = mvc(site, families, layout, messages);

		mvc.perform(get("/browse"))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("<title>" + TITLE + "</title>")))
				.andExpect(content().string(containsString("<h1>Browse families</h1>")))
				.andExpect(content().string(containsString("120 families")))
				.andExpect(content().string(containsString("href=\"/results?q=family%3AAsteraceae\"")))
				.andExpect(content().string(containsString(">Asteraceae</a>")))
				.andExpect(content().string(containsString("href=\"/browse?page=2\"")))
				.andExpect(content().string(containsString("Page 1 of 2")));
		verify(site, families, layout, messages);
	}

	@Test
	void browsePageShowsEmptyState() throws Exception {
		var site = (Site) createMock(Site.class);
		var families = (FamilyBrowseService) createMock(FamilyBrowseService.class);
		var layout = (PortalLayoutService) createMock(PortalLayoutService.class);
		var messages = (MessageSource) createMock(MessageSource.class);
		var locale = Locale.UK;
		expect(site.defaultQuery()).andReturn(new PowoDefaultQuery());
		expect(site.defaultLocale()).andReturn(locale);
		expect(messages.getMessage("site.browse.title", null, locale)).andReturn(TITLE);
		expect(layout.page(TITLE)).andReturn(layoutPage());
		expect(families.page(anyObject(DefaultQueryOption.class), anyInt()))
				.andReturn(new FamilyPage(List.of(), 1, 0, 0));
		replay(site, families, layout, messages);

		var mvc = mvc(site, families, layout, messages);

		mvc.perform(get("/browse"))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("<h1>Browse families</h1>")))
				.andExpect(content().string(containsString("No families found.")))
				.andExpect(content().string(not(containsString("browse-pagination"))));
		verify(site, families, layout, messages);
	}

	@Test
	void browsePageRedirectsPastLastPage() throws Exception {
		var site = (Site) createMock(Site.class);
		var families = (FamilyBrowseService) createMock(FamilyBrowseService.class);
		var layout = (PortalLayoutService) createMock(PortalLayoutService.class);
		var messages = (MessageSource) createMock(MessageSource.class);
		expect(site.defaultQuery()).andReturn(new PowoDefaultQuery());
		expect(families.page(anyObject(DefaultQueryOption.class), anyInt()))
				.andReturn(new FamilyPage(List.of(), 99, 3, 120));
		replay(site, families, layout, messages);

		var mvc = mvc(site, families, layout, messages);

		mvc.perform(get("/browse").param("page", "99"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/browse?page=3"));
		verify(site, families, layout, messages);
	}
}
