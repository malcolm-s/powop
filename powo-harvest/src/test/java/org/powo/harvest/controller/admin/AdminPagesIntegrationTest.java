package org.powo.harvest.controller.admin;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.util.Set;
import java.util.regex.Pattern;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.powo.api.OrganisationService;
import org.powo.api.ResourceService;
import org.powo.harvest.boot.HarvestTestConfiguration;
import org.powo.harvest.boot.HarvestWebMvcConfiguration;
import org.powo.model.constants.ContentType;
import org.powo.model.constants.TaxonMode;
import org.powo.model.registry.Organisation;
import org.powo.model.registry.Resource;
import org.powo.test.DataManagementSupport;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.orm.jpa.support.OpenEntityManagerInViewFilter;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.test.context.web.WebAppConfiguration;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

@ExtendWith(SpringExtension.class)
@WebAppConfiguration
@ContextConfiguration(classes = { HarvestTestConfiguration.class, HarvestWebMvcConfiguration.class })
public class AdminPagesIntegrationTest {

	@Autowired
	private WebApplicationContext wac;

	@Autowired
	private DataManagementSupport data;

	@Autowired
	private OrganisationService organisationService;

	@Autowired
	private ResourceService resourceService;

	private MockMvc mvc;

	private Organisation organisation;

	private Resource resource;

	@BeforeEach
	public void setUp() throws Exception {
		organisation = data.createSource("admin-org", "http://admin.org", "Admin Org");
		resource = data.createResource(organisation, "admin-res", "https://example.org/admin.zip");
		data.save();
		mvc = MockMvcBuilders.webAppContextSetup(wac)
				.addFilters(wac.getBean(OpenEntityManagerInViewFilter.class))
				.apply(springSecurity())
				.build();
	}

	@AfterEach
	public void tearDown() {
		data.clear();
	}

	@Test
	public void unauthenticatedAdminPageRedirectsToLogin() throws Exception {
		mvc.perform(get("/admin/resources"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/admin/login"));
	}

	@Test
	public void loginPageAndAssetArePublic() throws Exception {
		mvc.perform(get("/admin/login"))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("name=\"username\"")))
				.andExpect(content().string(containsString("name=\"_csrf\"")));
		mvc.perform(get("/admin/assets/admin.css"))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("body")));
	}

	@Test
	public void formLoginStartsASession() throws Exception {
		var page = mvc.perform(get("/admin/login")).andExpect(status().isOk()).andReturn();
		var session = (MockHttpSession) page.getRequest().getSession(true);
		var token = csrfToken(page.getResponse().getContentAsString());
		var result = mvc.perform(post("/admin/login")
				.session(session)
				.param("_csrf", token)
				.param("username", "admin")
				.param("password", "password"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/admin/resources"))
				.andReturn();

		assertNotNull(result.getRequest().getSession(false), "a session is needed after form login");

		mvc.perform(get("/admin/resources").session(session))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("admin-res")));
	}

	@Test
	public void badLoginShowsError() throws Exception {
		var page = mvc.perform(get("/admin/login")).andExpect(status().isOk()).andReturn();
		var session = (MockHttpSession) page.getRequest().getSession(true);
		var token = csrfToken(page.getResponse().getContentAsString());
		mvc.perform(post("/admin/login")
				.session(session)
				.param("_csrf", token)
				.param("username", "admin")
				.param("password", "wrong"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/admin/login?error"));
		mvc.perform(get("/admin/login?error"))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("Login unsuccessful")));
	}

	@Test
	public void basicAuthDoesNotOpenAdminPages() throws Exception {
		mvc.perform(get("/admin/resources").with(httpBasic("admin", "password")))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/admin/login"));
	}

	@Test
	public void contextPathIsUsedInLinksAndRedirects() throws Exception {
		mvc.perform(get("/harvester/admin/login").contextPath("/harvester"))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("action=\"/harvester/admin/login\"")))
				.andExpect(content().string(containsString("href=\"/harvester/admin/assets/admin.css\"")));
		mvc.perform(get("/harvester/admin/resources").contextPath("/harvester"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/harvester/admin/login"));
		mvc.perform(get("/harvester/admin/resources").contextPath("/harvester").with(user("admin")))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("href=\"/harvester/admin/resources\"")));
	}

	@Test
	public void resourceEditAndOrganisationDetailThroughForms() throws Exception {
		var session = login();
		var detail = mvc.perform(get("/admin/organisations/admin-org").session(session))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("admin-res")))
				.andReturn();
		assertNotNull(csrfToken(detail.getResponse().getContentAsString()));

		var edit = mvc.perform(get("/admin/resources/admin-res").session(session))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("value=\"admin-res\"")))
				.andReturn();
		var token = csrfToken(edit.getResponse().getContentAsString());
		mvc.perform(post("/admin/resources/admin-res")
				.session(session)
				.param("_csrf", token)
				.param("title", "Updated Resource")
				.param("uri", "https://example.org/updated.zip")
				.param("organisation", "admin-org")
				.param("taxonMode", "TAXONOMY")
				.param("skippedContentTypes", "Image", "Reference"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/admin/resources/admin-res"));

		var updated = resourceService.find("admin-res");
		assertNotNull(updated);
		assertEquals("Updated Resource", updated.getTitle());
		assertEquals("https://example.org/updated.zip", updated.getUri());
		assertEquals(TaxonMode.TAXONOMY, updated.getTaxonMode());
		assertTrue(updated.getSkippedContentTypes().containsAll(Set.of(ContentType.Image, ContentType.Reference)));

		mvc.perform(get("/admin/organisations/admin-org").session(session))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("Updated Resource")));
	}

	@Test
	public void logoutEndsSessionAndRunsPageRendersActions() throws Exception {
		var session = login();
		mvc.perform(get("/admin/runs").session(session))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("Harvest all")))
				.andExpect(content().string(containsString("Reindex")));

		var config = mvc.perform(get("/admin/config").session(session))
				.andExpect(status().isOk())
				.andReturn();
		var token = csrfToken(config.getResponse().getContentAsString());
		mvc.perform(post("/admin/logout")
				.session(session)
				.param("_csrf", token))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/admin/login?logout"));
		assertTrue(session.isInvalid(), "logout must invalidate the session");
		mvc.perform(get("/admin/login?logout"))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("You are now logged out.")));
	}

	@Test
	public void authenticatedResourceListRendersSeededResource() throws Exception {
		mvc.perform(get("/admin/resources").with(user("admin")))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("admin-res")))
				.andExpect(content().string(containsString("Admin Org")))
				.andExpect(content().string(containsString("Never")))
				.andExpect(content().string(containsString("name=\"_csrf\"")));
	}

	@Test
	public void createOrganisationAndResourceThroughForms() throws Exception {
		mvc.perform(post("/admin/organisations")
				.with(user("admin"))
				.with(csrf())
				.param("title", "Form Org")
				.param("abbreviation", "FO")
				.param("description", "Form description")
				.param("bibliographicCitation", "")
				.param("subject", "Plants"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/admin/organisations"));

		assertNotNull(organisationService.find("Form-Org"), "the organisation must be saved");

		mvc.perform(post("/admin/resources")
				.with(user("admin"))
				.with(csrf())
				.param("title", "Form Resource")
				.param("uri", "https://example.org/form.zip")
				.param("organisation", "Form-Org")
				.param("taxonMode", "NAMES")
				.param("skippedContentTypes", "Image"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/admin/resources"));

		var created = resourceService.find("Form-Resource");
		assertNotNull(created, "the resource must be saved");
		assertNotNull(created.getOrganisation());
		assertNotNull(created.getSkippedContentTypes());

		mvc.perform(post("/admin/resources/Form-Resource/delete")
				.with(user("admin"))
				.with(csrf()))
				.andExpect(status().is3xxRedirection());
		assertNull(resourceService.find("Form-Resource"), "the resource must be deleted");
	}

	@Test
	public void adminPostWithoutCsrfIsForbidden() throws Exception {
		mvc.perform(post("/admin/resources")
				.with(user("admin"))
				.param("title", "No CSRF")
				.param("uri", "https://example.org/no-csrf.zip")
				.param("organisation", "admin-org"))
				.andExpect(status().isForbidden());
		assertNull(resourceService.find("No-CSRF"));
	}

	@Test
	public void importConfigurationWithResourcesThroughForm() throws Exception {
		var session = login();
		var page = mvc.perform(get("/admin/config").session(session))
				.andExpect(status().isOk())
				.andReturn();
		var token = csrfToken(page.getResponse().getContentAsString());
		var json = "{\"organisations\":[{\"identifier\":\"loaded-org\",\"title\":\"Loaded Org\","
				+ "\"abbreviation\":\"LO\",\"resources\":[{\"identifier\":\"loaded-res\","
				+ "\"title\":\"Loaded Res\",\"uri\":\"https://example.org/loaded.zip\","
				+ "\"taxonMode\":\"TAXONOMY\",\"skippedContentTypes\":[\"Image\"]}]}]}";
		var file = new MockMultipartFile("file", "config.json", MediaType.APPLICATION_JSON_VALUE,
				json.getBytes(StandardCharsets.UTF_8));

		mvc.perform(multipart("/admin/config/import")
				.file(file)
				.queryParam("_csrf", token)
				.session(session))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/admin/config"));

		var importedOrganisation = organisationService.find("loaded-org");
		assertNotNull(importedOrganisation, "the imported organisation must be saved");
		var importedResource = resourceService.find("loaded-res");
		assertNotNull(importedResource, "the imported resource must be saved");
		assertEquals(TaxonMode.TAXONOMY, importedResource.getTaxonMode());
		assertTrue(importedResource.getSkippedContentTypes().contains(ContentType.Image));
		var orgDetail = mvc.perform(get("/admin/organisations/loaded-org").session(session))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("Loaded Res")))
				.andReturn();
		assertNotNull(csrfToken(orgDetail.getResponse().getContentAsString()));
	}

	private MockHttpSession login() throws Exception {
		var session = new MockHttpSession();
		var page = mvc.perform(get("/admin/login").session(session))
				.andExpect(status().isOk())
				.andReturn();
		mvc.perform(post("/admin/login")
				.session(session)
				.param("_csrf", csrfToken(page.getResponse().getContentAsString()))
				.param("username", "admin")
				.param("password", "password"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/admin/resources"));
		return session;
	}

	private static String csrfToken(final String html) {
		var matcher = Pattern.compile("name=\"_csrf\" value=\"([^\"]+)\"").matcher(html);
		assertTrue(matcher.find(), "page must render a CSRF token");
		return matcher.group(1);
	}

	@Test
	public void apiKeepsBasicAuthAndPublicGet() throws Exception {
		mvc.perform(get("/api/1/resource").accept(MediaType.APPLICATION_JSON))
				.andExpect(status().isOk());
		mvc.perform(post("/api/1/resource/unknown/run"))
				.andExpect(status().isUnauthorized());
		mvc.perform(post("/api/1/resource/unknown/run")
				.with(httpBasic("admin", "password")))
				.andExpect(status().isNotFound());
	}
}
