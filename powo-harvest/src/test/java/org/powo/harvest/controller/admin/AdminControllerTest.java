package org.powo.harvest.controller.admin;

import static org.easymock.EasyMock.anyObject;
import static org.easymock.EasyMock.capture;
import static org.easymock.EasyMock.createMock;
import static org.easymock.EasyMock.expect;
import static org.easymock.EasyMock.expectLastCall;
import static org.easymock.EasyMock.getCurrentArguments;
import static org.easymock.EasyMock.newCapture;
import static org.easymock.EasyMock.replay;
import static org.easymock.EasyMock.verify;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;

import org.easymock.Capture;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.powo.api.OrganisationService;
import org.powo.api.ResourceService;
import org.powo.api.job.JobLaunchRequest;
import org.powo.api.job.JobLauncher;
import org.powo.harvest.service.ConfigurationService;
import org.powo.harvest.service.HarvestRunService;
import org.powo.harvest.service.JobExecutionService;
import org.powo.model.constants.ContentType;
import org.powo.model.constants.TaxonMode;
import org.powo.model.marshall.json.CustomObjectMapperFactory;
import org.powo.model.registry.Organisation;
import org.powo.model.registry.Resource;
import org.springframework.batch.core.repository.explore.JobExplorer;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.security.web.csrf.DefaultCsrfToken;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.servlet.ViewResolver;


class AdminControllerTest {

	private OrganisationService organisationService;

	private ResourceService resourceService;

	private JobLauncher jobLauncher;

	private JobExplorer jobExplorer;

	private HarvestRunService harvestRunService;

	private static tools.jackson.databind.ObjectMapper jsonMapper(final OrganisationService organisationService) {
		var factory = new CustomObjectMapperFactory();
		factory.setOrganisationService(organisationService);
		return factory.getObject();
	}

	private MockMvc mvc;

	private Organisation organisation;

	private Resource resource;

	@BeforeEach
	void setUp() {
		organisationService = createMock(OrganisationService.class);
		resourceService = createMock(ResourceService.class);
		jobLauncher = createMock(JobLauncher.class);
		jobExplorer = createMock(JobExplorer.class);
		harvestRunService = new HarvestRunService(resourceService, jobLauncher);
		var jobExecutionService = new JobExecutionService(jobExplorer);

		organisation = Organisation.builder()
				.title("Org One")
				.abbreviation("O1")
				.description("Org description")
				.bibliographicCitation("Citation")
				.subject("Plants")
				.build();
		organisation.setIdentifier("org-one");

		resource = new Resource();
		resource.setIdentifier("res-one");
		resource.setTitle("Res One");
		resource.setUri("https://example.org/res.zip");
		resource.setOrganisation(organisation);
		resource.setTaxonMode(TaxonMode.NAMES);
		resource.setSkippedContentTypes(new LinkedHashSet<>(Set.of(ContentType.Image)));

		var engine = gg.jte.TemplateEngine.createPrecompiled(gg.jte.ContentType.Html);
		var properties = new gg.jte.springframework.boot.autoconfigure.JteProperties();
		properties.setTemplateSuffix(".jte");
		ViewResolver viewResolver = new gg.jte.springframework.boot.autoconfigure.JteViewResolver(engine, properties);

		mvc = MockMvcBuilders.standaloneSetup(
				new AdminHomeController(harvestRunService),
				new AdminResourceController(harvestRunService, resourceService, organisationService,
						jobExecutionService),
				new AdminOrganisationController(harvestRunService, organisationService, jobExecutionService),
				new AdminRunController(harvestRunService, jobExecutionService),
				new AdminConfigController(harvestRunService, new ConfigurationService(organisationService),
						jsonMapper(organisationService)))
				.setViewResolvers(viewResolver)
				.build();
	}

	@Test
	void resourcesListShowsRunOrderAndLastRun() throws Exception {
		var contentOnly = new Resource();
		contentOnly.setIdentifier("alpha");
		contentOnly.setTitle("Alpha Content");
		contentOnly.setUri("https://example.org/alpha.zip");
		contentOnly.setOrganisation(organisation);
		contentOnly.setTaxonMode(TaxonMode.NONE);

		expect(resourceService.list()).andReturn(List.of(contentOnly, resource));
		expect(jobExplorer.getJobNames()).andReturn(List.of());
		replay(organisationService, resourceService, jobLauncher, jobExplorer);

		var body = mvc.perform(get("/admin/resources"))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("Res One")))
				.andExpect(content().string(containsString("Import names")))
				.andExpect(content().string(containsString("Content only")))
				.andExpect(content().string(containsString("Image")))
				.andExpect(content().string(containsString("Never")))
				.andExpect(content().string(containsString("name=\"_csrf\"")))
				.andReturn().getResponse().getContentAsString();

		assertTrue(body.indexOf("Res One") < body.indexOf("Alpha Content"),
				"resources must be ordered by run order");
		verify(organisationService, resourceService, jobLauncher, jobExplorer);
	}

	@Test
	void createResourceRedirectsAndSaves() throws Exception {
		var saved = new AtomicReference<Resource>();
		expect(organisationService.find("org-one")).andReturn(organisation);
		expect(resourceService.find("New-Resource")).andReturn(null);
		expect(resourceService.save(anyObject(Resource.class))).andAnswer(() -> {
			saved.set((Resource) getCurrentArguments()[0]);
			return saved.get();
		});
		replay(organisationService, resourceService, jobLauncher, jobExplorer);

		mvc.perform(post("/admin/resources")
				.with(AdminControllerTest::csrf)
				.param("title", "New Resource")
				.param("uri", "https://example.org/new.zip")
				.param("organisation", "org-one")
				.param("taxonMode", "TAXONOMY")
				.param("imagePrefix", "https://img.example.org/")
				.param("skippedContentTypes", "Image", "Reference"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/admin/resources"))
				.andExpect(flash().attribute("message", "Created New Resource"));

		var created = saved.get();
		assertEquals("New-Resource", created.getIdentifier());
		assertEquals("New Resource", created.getTitle());
		assertEquals(TaxonMode.TAXONOMY, created.getTaxonMode());
		assertEquals(organisation, created.getOrganisation());
		assertEquals("https://img.example.org/", created.getImagePrefix());
		assertEquals(Set.of(ContentType.Image, ContentType.Reference), created.getSkippedContentTypes());
		verify(organisationService, resourceService, jobLauncher, jobExplorer);
	}

	@Test
	void createResourceShowsValidationErrors() throws Exception {
		expect(organisationService.list()).andReturn(List.of(organisation));
		replay(organisationService, resourceService, jobLauncher, jobExplorer);

		mvc.perform(post("/admin/resources")
				.with(AdminControllerTest::csrf)
				.param("title", "")
				.param("uri", "")
				.param("organisation", "org-one"))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("title must not be empty")))
				.andExpect(content().string(containsString("uri must not be empty")));
		verify(organisationService, resourceService, jobLauncher, jobExplorer);
	}

	@Test
	void editResourceFormShowsValuesAndOptions() throws Exception {
		expect(resourceService.find("res-one")).andReturn(resource);
		expect(organisationService.list()).andReturn(List.of(organisation));
		replay(organisationService, resourceService, jobLauncher, jobExplorer);

		mvc.perform(get("/admin/resources/res-one"))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("value=\"Res One\"")))
				.andExpect(content().string(containsString("value=\"https://example.org/res.zip\"")))
				.andExpect(content().string(containsString("value=\"NAMES\" selected")))
				.andExpect(content().string(containsString("value=\"Image\" checked")))
				.andExpect(content().string(containsString("res-one")));
		verify(organisationService, resourceService, jobLauncher, jobExplorer);
	}

	@Test
	void updateResourceCopiesFields() throws Exception {
		expect(resourceService.find("res-one")).andReturn(resource);
		expect(organisationService.find("org-one")).andReturn(organisation);
		expect(resourceService.save(resource)).andReturn(resource);
		replay(organisationService, resourceService, jobLauncher, jobExplorer);

		mvc.perform(post("/admin/resources/res-one")
				.with(AdminControllerTest::csrf)
				.param("title", "Updated title")
				.param("uri", "https://example.org/updated.zip")
				.param("organisation", "org-one")
				.param("taxonMode", "NONE")
				.param("skippedContentTypes", "Reference"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/admin/resources/res-one"))
				.andExpect(flash().attribute("message", "Updated Updated title"));

		assertEquals("res-one", resource.getIdentifier());
		assertEquals("Updated title", resource.getTitle());
		assertEquals("https://example.org/updated.zip", resource.getUri());
		assertEquals(TaxonMode.NONE, resource.getTaxonMode());
		assertEquals(Set.of(ContentType.Reference), resource.getSkippedContentTypes());
		verify(organisationService, resourceService, jobLauncher, jobExplorer);
	}

	@Test
	void runResourceLaunchesHarvestAndRejectsSecondRun() throws Exception {
		expect(resourceService.find("res-one")).andReturn(resource).anyTimes();
		expect(resourceService.load("res-one")).andReturn(resource);
		Capture<JobLaunchRequest> request = newCapture();
		jobLauncher.launch(capture(request));
		expectLastCall();
		replay(organisationService, resourceService, jobLauncher, jobExplorer);

		mvc.perform(post("/admin/resources/res-one/run").with(AdminControllerTest::csrf))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/admin/resources"))
				.andExpect(flash().attribute("message", "Started harvesting Res One"));
		assertEquals("DarwinCoreArchiveHarvesting", request.getValue().getJob());
		assertEquals("org-one", request.getValue().getParameters().get("authority.name"));
		assertEquals("res-one", request.getValue().getParameters().get("resource.identifier"));

		mvc.perform(post("/admin/resources/res-one/run").with(AdminControllerTest::csrf))
				.andExpect(status().is3xxRedirection())
				.andExpect(flash().attribute("error", "A harvest is already running"));
		verify(organisationService, resourceService, jobLauncher, jobExplorer);
	}

	@Test
	void deleteResourceConfirmationAndDelete() throws Exception {
		expect(resourceService.find("res-one")).andReturn(resource).times(2);
		resourceService.delete("res-one");
		expectLastCall();
		replay(organisationService, resourceService, jobLauncher, jobExplorer);

		mvc.perform(get("/admin/resources/res-one/delete"))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("Delete Res One?")))
				.andExpect(content().string(containsString("/admin/resources/res-one/delete")));
		mvc.perform(post("/admin/resources/res-one/delete").with(AdminControllerTest::csrf))
				.andExpect(status().is3xxRedirection())
				.andExpect(flash().attribute("message", "Deleted Res One"));
		verify(organisationService, resourceService, jobLauncher, jobExplorer);
	}

	@Test
	void organisationListAndEditShowResources() throws Exception {
		organisation.setResources(List.of(resource));
		expect(organisationService.list()).andReturn(List.of(organisation));
		expect(organisationService.find("org-one")).andReturn(organisation);
		expect(jobExplorer.getJobNames()).andReturn(List.of()).anyTimes();
		replay(organisationService, resourceService, jobLauncher, jobExplorer);

		mvc.perform(get("/admin/organisations"))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("Org One")))
				.andExpect(content().string(containsString("O1")));
		mvc.perform(get("/admin/organisations/org-one"))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("value=\"Org One\"")))
				.andExpect(content().string(containsString("Res One")))
				.andExpect(content().string(containsString("resources/new?organisation=org-one")));
		verify(organisationService, resourceService, jobLauncher, jobExplorer);
	}

	@Test
	void createAndUpdateOrganisation() throws Exception {
		var saved = new AtomicReference<Organisation>();
		expect(organisationService.find("New-Org")).andReturn(null);
		expect(organisationService.save(anyObject(Organisation.class))).andAnswer(() -> {
			saved.set((Organisation) getCurrentArguments()[0]);
			return saved.get();
		});
		replay(organisationService, resourceService, jobLauncher, jobExplorer);

		mvc.perform(post("/admin/organisations")
				.with(AdminControllerTest::csrf)
				.param("title", "New Org")
				.param("abbreviation", "NO")
				.param("description", "Description")
				.param("bibliographicCitation", "Citation")
				.param("subject", "Plants"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/admin/organisations"))
				.andExpect(flash().attribute("message", "Created New Org"));
		assertEquals("New-Org", saved.get().getIdentifier());
		assertEquals("NO", saved.get().getAbbreviation());
		verify(organisationService, resourceService, jobLauncher, jobExplorer);
	}

	@Test
	void createOrganisationShowsValidationErrors() throws Exception {
		replay(organisationService, resourceService, jobLauncher, jobExplorer);

		mvc.perform(post("/admin/organisations")
				.with(AdminControllerTest::csrf)
				.param("title", "")
				.param("abbreviation", ""))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("title must not be empty")))
				.andExpect(content().string(containsString("abbreviation must not be empty")));
		verify(organisationService, resourceService, jobLauncher, jobExplorer);
	}

	@Test
	void updateAndDeleteOrganisation() throws Exception {
		expect(organisationService.find("org-one")).andReturn(organisation).times(3);
		expect(organisationService.save(organisation)).andReturn(organisation);
		organisationService.delete("org-one");
		expectLastCall();
		replay(organisationService, resourceService, jobLauncher, jobExplorer);

		mvc.perform(post("/admin/organisations/org-one")
				.with(AdminControllerTest::csrf)
				.param("title", "Org Updated")
				.param("abbreviation", "OU")
				.param("description", "New description")
				.param("bibliographicCitation", "New citation")
				.param("subject", "New subject"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/admin/organisations/org-one"))
				.andExpect(flash().attribute("message", "Updated Org Updated"));
		assertEquals("Org Updated", organisation.getTitle());
		assertEquals("OU", organisation.getAbbreviation());
		assertEquals("New description", organisation.getDescription());
		assertEquals("New citation", organisation.getBibliographicCitation());
		assertEquals("New subject", organisation.getSubject());

		mvc.perform(get("/admin/organisations/org-one/delete"))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("Delete Org Updated?")))
				.andExpect(content().string(containsString("/admin/organisations/org-one/delete")));
		mvc.perform(post("/admin/organisations/org-one/delete").with(AdminControllerTest::csrf))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/admin/organisations"))
				.andExpect(flash().attribute("message", "Deleted Org Updated"));
		verify(organisationService, resourceService, jobLauncher, jobExplorer);
	}

	@Test
	void configImportRejectsEmptyFileAndLoadsConfiguration() throws Exception {
		var saved = new AtomicReference<Organisation>();
		expect(organisationService.save(anyObject(Organisation.class))).andAnswer(() -> {
			saved.set((Organisation) getCurrentArguments()[0]);
			return saved.get();
		});
		replay(organisationService, resourceService, jobLauncher, jobExplorer);

		mvc.perform(multipart("/admin/config/import")
				.file(new MockMultipartFile("file", "config.json", MediaType.APPLICATION_JSON_VALUE, new byte[0]))
				.with(AdminControllerTest::csrf))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/admin/config"))
				.andExpect(flash().attribute("error", "Choose a configuration file"));

		var json = "{\"organisations\":[{\"identifier\":\"loaded-org\",\"title\":\"Loaded Org\","
				+ "\"abbreviation\":\"LO\"}]}";
		mvc.perform(multipart("/admin/config/import")
				.file(new MockMultipartFile("file", "config.json", MediaType.APPLICATION_JSON_VALUE,
						json.getBytes(StandardCharsets.UTF_8)))
				.with(AdminControllerTest::csrf))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/admin/config"))
				.andExpect(flash().attribute("message", "Loaded configuration"));
		assertEquals("loaded-org", saved.get().getIdentifier());
		assertEquals("Loaded Org", saved.get().getTitle());
		verify(organisationService, resourceService, jobLauncher, jobExplorer);
	}

	@Test
	void runsPageAndRunAll() throws Exception {
		expect(jobExplorer.getJobNames()).andReturn(List.of());
		expect(resourceService.list()).andReturn(List.of());
		Capture<JobLaunchRequest> request = newCapture();
		jobLauncher.launch(capture(request));
		expectLastCall();
		replay(organisationService, resourceService, jobLauncher, jobExplorer);

		mvc.perform(get("/admin/runs"))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("No runs yet.")));
		mvc.perform(post("/admin/runs/run-all").with(AdminControllerTest::csrf))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/admin/runs"))
				.andExpect(flash().attribute("message", "Started harvesting all resources"));
		assertEquals("ReIndex", request.getValue().getJob());
		verify(organisationService, resourceService, jobLauncher, jobExplorer);
	}

	@Test
	void loginAndConfigPagesRender() throws Exception {
		replay(organisationService, resourceService, jobLauncher, jobExplorer);

		mvc.perform(get("/admin/login"))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("name=\"username\"")))
				.andExpect(content().string(containsString("action=\"/admin/login\"")))
				.andExpect(content().string(not(containsString("A harvest is running."))));
		mvc.perform(get("/admin/config").with(request -> {
			request.setUserPrincipal(() -> "admin");
			return request;
		}))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("Signed in as <strong>admin</strong>")))
				.andExpect(content().string(containsString("Export configuration")));
		verify(organisationService, resourceService, jobLauncher, jobExplorer);
	}

	private static MockHttpServletRequest csrf(MockHttpServletRequest request) {
		CsrfToken token = new DefaultCsrfToken("X-CSRF-TOKEN", "_csrf", "test-token");
		request.setAttribute(CsrfToken.class.getName(), token);
		return request;
	}
}
