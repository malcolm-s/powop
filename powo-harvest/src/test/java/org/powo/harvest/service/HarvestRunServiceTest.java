package org.powo.harvest.service;

import static org.easymock.EasyMock.anyObject;
import static org.easymock.EasyMock.createMock;
import static org.easymock.EasyMock.expect;
import static org.easymock.EasyMock.expectLastCall;
import static org.easymock.EasyMock.getCurrentArguments;
import static org.easymock.EasyMock.replay;
import static org.easymock.EasyMock.verify;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.powo.api.ResourceService;
import org.powo.api.job.JobLaunchRequest;
import org.powo.api.job.JobLauncher;
import org.powo.factories.JobRequestFactory;
import org.powo.model.constants.ContentType;
import org.powo.model.constants.TaxonMode;
import org.powo.model.registry.Organisation;
import org.powo.model.registry.Resource;

public class HarvestRunServiceTest {

	private Resource resource(String identifier, TaxonMode mode, Set<ContentType> skipped) {
		var organisation = new Organisation();
		organisation.setIdentifier("org");
		var resource = new Resource();
		resource.setIdentifier(identifier);
		resource.setTitle(identifier);
		resource.setUri("https://example.org/" + identifier + ".zip");
		resource.setOrganisation(organisation);
		resource.setTaxonMode(mode);
		resource.setSkippedContentTypes(skipped);
		return resource;
	}

	@Test
	public void testRunAllOrdersResourcesByTaxonModeThenReindex() throws Exception {
		var resourceService = (ResourceService) createMock(ResourceService.class);
		var jobLauncher = (JobLauncher) createMock(JobLauncher.class);
		var content = resource("content", TaxonMode.NONE, Set.of(ContentType.Reference));
		var taxonomy = resource("taxonomy", TaxonMode.TAXONOMY, Set.of());
		var names = resource("names", TaxonMode.NAMES, Set.of());
		expect(resourceService.list()).andReturn(List.of(content, taxonomy, names));
		var requests = new ArrayList<JobLaunchRequest>();
		jobLauncher.launch(anyObject(JobLaunchRequest.class));
		expectLastCall().andAnswer(() -> {
			requests.add((JobLaunchRequest) getCurrentArguments()[0]);
			return null;
		}).times(4);
		replay(resourceService, jobLauncher);

		var service = new HarvestRunService(resourceService, jobLauncher);
		service.runAll();
		assertTrue(service.isRunning());
		for (var i = 0; i < 4; i++) {
			service.onJobFinished();
		}
		assertFalse(service.isRunning());

		assertEquals(List.of(JobRequestFactory.HARVEST_JOB, JobRequestFactory.HARVEST_JOB,
				JobRequestFactory.HARVEST_JOB, JobRequestFactory.REINDEX_JOB),
				requests.stream().map(JobLaunchRequest::getJob).toList());
		assertEquals(List.of("names", "taxonomy", "content"), requests.stream()
				.limit(3)
				.map(request -> request.getParameters().get("resource.identifier"))
				.toList());
		assertEquals("IMPORT_NAMES", requests.get(0).getParameters().get("taxon.processing.mode"));
		assertEquals("IMPORT_TAXONOMY", requests.get(1).getParameters().get("taxon.processing.mode"));
		assertEquals("SKIP_TAXA", requests.get(2).getParameters().get("taxon.processing.mode"));
		assertEquals("SKIP_REFERENCES", requests.get(2).getParameters().get("reference.processing.mode"));
		assertEquals("IMPORT_IMAGES", requests.get(2).getParameters().get("image.processing.mode"));
		verify(resourceService, jobLauncher);
	}

}
