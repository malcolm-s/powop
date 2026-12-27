package org.powo.job.dwc;

import static org.easymock.EasyMock.anyString;
import static org.easymock.EasyMock.expect;
import static org.easymock.EasyMock.getCurrentArguments;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.InetSocketAddress;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import jakarta.persistence.EntityManagerFactory;
import jakarta.validation.Validation;
import jakarta.validation.Validator;

import org.easymock.EasyMock;
import org.powo.model.BaseData;
import org.powo.model.registry.Organisation;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;
import org.powo.harvest.common.ChunkPerformanceLoggingListener;
import org.powo.harvest.config.HarvestConversionConfiguration;
import org.powo.model.Annotation;
import org.powo.harvest.common.GetResourceClient;
import org.powo.harvest.common.HarvestRunListener;
import org.powo.harvest.jobconfig.DarwinCoreArchiveHarvestingJobConfiguration;
import org.powo.harvest.service.HarvestRunService;
import org.powo.job.dwc.read.ArchiveMetadataReader;
import org.powo.job.dwc.read.ArchiveUnpacker;
import org.powo.persistence.repository.AnnotationRepository;
import org.powo.persistence.repository.ConceptRepository;
import org.powo.persistence.repository.DescriptionRepository;
import org.powo.persistence.repository.DistributionRepository;
import org.powo.persistence.repository.IdentificationRepository;
import org.powo.persistence.repository.IdentifierRepository;
import org.powo.persistence.repository.ImageRepository;
import org.powo.persistence.repository.MeasurementOrFactRepository;
import org.powo.persistence.repository.OrganisationRepository;
import org.powo.persistence.repository.ReferenceRepository;
import org.powo.persistence.repository.ResourceRepository;
import org.powo.persistence.repository.TaxonRepository;
import org.powo.persistence.repository.TypeAndSpecimenRepository;
import org.powo.persistence.repository.VernacularNameRepository;
import org.springframework.batch.core.BatchStatus;
import org.springframework.batch.core.ExitStatus;
import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.job.JobExecution;
import org.springframework.batch.core.job.JobInstance;
import org.springframework.batch.core.job.parameters.JobParametersBuilder;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.repository.support.ResourcelessJobRepository;
import org.springframework.batch.core.scope.StepScope;
import org.springframework.batch.core.step.StepExecution;
import org.springframework.batch.infrastructure.item.ItemWriter;
import org.springframework.batch.infrastructure.item.file.BufferedReaderFactory;
import org.springframework.batch.infrastructure.item.file.DefaultBufferedReaderFactory;
import org.springframework.batch.infrastructure.support.transaction.ResourcelessTransactionManager;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.core.io.ClassPathResource;
import org.springframework.transaction.PlatformTransactionManager;

public class HarvestJobContextTest {

	static class CollectingWriter implements ItemWriter<BaseData> {

		final List<BaseData> items = new ArrayList<>();

		@Override
		public void write(org.springframework.batch.infrastructure.item.Chunk<? extends BaseData> chunk) {
			for (var item : chunk) {
				items.add(item);
			}
		}
	}

	@Configuration
	@Import(HarvestConversionConfiguration.class)
	static class HarvestJobTestConfiguration {

		@Bean
		public static StepScope stepScope() {
			var scope = new StepScope();
			scope.setAutoProxy(false);
			return scope;
		}

		@Bean
		public GetResourceClient getResourceClient() {
			return new GetResourceClient();
		}

		@Bean
		public JobRepository jobRepository() {
			return new ResourcelessJobRepository();
		}

		@Bean
		public PlatformTransactionManager transactionManager() {
			return new ResourcelessTransactionManager();
		}

		@Bean(name = "entityManagerFactory")
		public EntityManagerFactory entityManagerFactory() {
			return EasyMock.createNiceMock(EntityManagerFactory.class);
		}

		@Bean
		@Primary
		public CollectingWriter testItemWriter() {
			return new CollectingWriter();
		}

		@Bean
		public Validator validator() {
			return Validation.buildDefaultValidatorFactory().getValidator();
		}

		@Bean
		public BufferedReaderFactory bufferedReaderFactory() {
			return new DefaultBufferedReaderFactory();
		}

		@Bean
		public OrganisationRepository organisations() {
			return EasyMock.createNiceMock(OrganisationRepository.class);
		}

		@Bean
		public ResourceRepository resources() {
			return EasyMock.createNiceMock(ResourceRepository.class);
		}

		@Bean
		public TaxonRepository taxa() {
			return EasyMock.createNiceMock(TaxonRepository.class);
		}

		@Bean
		public ReferenceRepository references() {
			return EasyMock.createNiceMock(ReferenceRepository.class);
		}

		@Bean
		public ImageRepository images() {
			return EasyMock.createNiceMock(ImageRepository.class);
		}

		@Bean
		public AnnotationRepository annotations() {
			return EasyMock.createNiceMock(AnnotationRepository.class);
		}

		@Bean
		public DescriptionRepository descriptions() {
			return EasyMock.createNiceMock(DescriptionRepository.class);
		}

		@Bean
		public IdentifierRepository identifiers() {
			return EasyMock.createNiceMock(IdentifierRepository.class);
		}

		@Bean
		public IdentificationRepository identifications() {
			return EasyMock.createNiceMock(IdentificationRepository.class);
		}

		@Bean
		public DistributionRepository distributions() {
			return EasyMock.createNiceMock(DistributionRepository.class);
		}

		@Bean
		public MeasurementOrFactRepository measurements() {
			return EasyMock.createNiceMock(MeasurementOrFactRepository.class);
		}

		@Bean
		public VernacularNameRepository vernacularNames() {
			return EasyMock.createNiceMock(VernacularNameRepository.class);
		}

		@Bean
		public ConceptRepository concepts() {
			return EasyMock.createNiceMock(ConceptRepository.class);
		}

		@Bean
		public TypeAndSpecimenRepository types() {
			return EasyMock.createNiceMock(TypeAndSpecimenRepository.class);
		}

		@Bean
		public HarvestRunService harvestRunService() {
			return EasyMock.createNiceMock(HarvestRunService.class);
		}

		@Bean
		public SetTemporaryFilenamesTasklet setTemporaryFilenamesTasklet(
				@org.springframework.beans.factory.annotation.Value("${java.io.tmpdir}") String tmpDir) {
			return new SetTemporaryFilenamesTasklet(tmpDir);
		}

		@Bean
		public ArchiveUnpacker archiveUnpacker() {
			return new ArchiveUnpacker();
		}

		@Bean
		public ArchiveMetadataReader archiveMetadataReader(OrganisationRepository organisations, Validator validator) {
			return new ArchiveMetadataReader(organisations, validator);
		}

		@Bean
		public ReadArchiveMetadataTasklet readArchiveMetadataTasklet(ArchiveMetadataReader reader) {
			return new ReadArchiveMetadataTasklet(reader);
		}

		@Bean
		public DownloadArchiveTasklet downloadArchiveTasklet(GetResourceClient client) {
			return new DownloadArchiveTasklet(client);
		}

		@Bean
		public UnpackArchiveTasklet unpackArchiveTasklet(ArchiveUnpacker unpacker) {
			return new UnpackArchiveTasklet(unpacker);
		}

		@Bean
		public DeleteHarvestFilesTasklet deleteHarvestFilesTasklet() {
			return new DeleteHarvestFilesTasklet();
		}

		@Bean
		public HarvestRunListener harvestRunListener(HarvestRunService service) {
			return new HarvestRunListener(service);
		}

		@Bean
		public DwCProcessingExceptionProcessListener exceptionListener(AnnotationRepository annotations) {
			return new DwCProcessingExceptionProcessListener(annotations);
		}

		@Bean
		public ChunkPerformanceLoggingListener performanceListener() {
			return new ChunkPerformanceLoggingListener();
		}
	}

	@Test
	public void testNotModifiedFlowInSpringContext() throws Exception {
		var server = HttpServer.create(new InetSocketAddress(0), 0);
		server.createContext("/archive.zip", exchange -> {
			exchange.sendResponseHeaders(304, -1);
			exchange.close();
		});
		server.start();
		try (var context = new AnnotationConfigApplicationContext()) {
			context.register(HarvestJobTestConfiguration.class, DarwinCoreArchiveHarvestingJobConfiguration.class);
			context.refresh();
			var job = context.getBean(Job.class);
			var parameters = new JobParametersBuilder()
					.addString("authority.uri", "http://localhost:" + server.getAddress().getPort() + "/archive.zip")
					.addString("authority.name", "test")
					.addString("authority.last.harvested", "1000")
					.addString("resource.identifier", "resource:1")
					.toJobParameters();
			var execution = new JobExecution(1L, new JobInstance(1L, job.getName()), parameters);
			job.execute(execution);
			assertEquals(BatchStatus.COMPLETED, execution.getStatus());
			assertEquals("NOT_MODIFIED", execution.getExitStatus().getExitCode());
		} finally {
			server.stop(0);
		}
	}


	@Test
	public void testDescriptionsFlowInSpringContext() throws Exception {
		var bytes = new ClassPathResource("__files/sample-descriptions.zip").getInputStream().readAllBytes();
		var server = HttpServer.create(new InetSocketAddress(0), 0);
		server.createContext("/descriptions.zip", exchange -> {
			exchange.sendResponseHeaders(200, bytes.length);
			try (var output = exchange.getResponseBody()) {
				output.write(bytes);
			}
		});
		server.start();
		try (var context = new AnnotationConfigApplicationContext()) {
			context.register(HarvestJobTestConfiguration.class, DarwinCoreArchiveHarvestingJobConfiguration.class);
			context.refresh();
			var organisations = context.getBean(OrganisationRepository.class);
			var resources = context.getBean(ResourceRepository.class);
			var taxa = context.getBean(TaxonRepository.class);
			var descriptions = context.getBean(DescriptionRepository.class);
			var references = context.getBean(ReferenceRepository.class);
			var organisation = new Organisation();
			organisation.setIdentifier("test");
			var taxon = new org.powo.model.Taxon();
			taxon.setIdentifier("urn:lsid:ipni.org:names:30000046-2");
			expect(organisations.findByIdentifier(anyString())).andReturn(Optional.of(organisation)).anyTimes();
			expect(resources.findByIdentifier(anyString())).andReturn(Optional.empty()).anyTimes();
			expect(taxa.findByIdentifier(anyString())).andReturn(Optional.of(taxon)).anyTimes();
			expect(descriptions.findByIdentifier(anyString())).andReturn(Optional.empty()).anyTimes();
			expect(references.findByIdentifier(anyString())).andReturn(Optional.empty()).anyTimes();
			var annotations = context.getBean(AnnotationRepository.class);
			expect(annotations.save(org.easymock.EasyMock.anyObject(Annotation.class))).andReturn(null).anyTimes();
			EasyMock.replay(organisations, resources, taxa, descriptions, references, annotations);
			var job = context.getBean(Job.class);
			var parameters = new JobParametersBuilder()
					.addString("authority.uri", "http://localhost:" + server.getAddress().getPort() + "/descriptions.zip")
					.addString("authority.name", "test")
					.addString("authority.last.harvested", "1000")
					.addString("resource.identifier", "resource:1")
					.toJobParameters();
			var execution = new JobExecution(3L, new JobInstance(3L, job.getName()), parameters);
			job.execute(execution);
			assertEquals(BatchStatus.COMPLETED, execution.getStatus());
			assertEquals(ExitStatus.COMPLETED.getExitCode(), execution.getExitStatus().getExitCode());
			var writer = context.getBean(CollectingWriter.class);
			assertEquals(20, writer.items.size());
			var first = (org.powo.model.Description) writer.items.get(0);
			assertEquals("urn:kew.org:fz:gen:desc:40", first.getIdentifier());
			assertEquals("Evergreen trees or shrubs", first.getDescription());
			assertEquals("urn:lsid:ipni.org:names:30000046-2", first.getTaxon().getIdentifier());
			assertEquals("http://creativecommons.org/licenses/by-nc-sa/3.0", first.getLicense());
			assertTrue(first.getTypes() != null && !first.getTypes().isEmpty());
			assertTrue(first.getTaxon().getAuthorities().contains(organisation));
			var steps = stepNames(execution);
			assertFalse(steps.contains("importCoreFile"));
			assertFalse(steps.contains("importLinksOnly"));
			assertNotNull(step(execution, "processDescriptionFile"));
			EasyMock.verify(organisations, resources, taxa, descriptions, references);
		} finally {
			server.stop(0);
		}
	}

	@Test
	public void testNamesFlowInSpringContext() throws Exception {
		var bytes = new ClassPathResource("__files/sample-names.zip").getInputStream().readAllBytes();
		var server = HttpServer.create(new InetSocketAddress(0), 0);
		server.createContext("/names.zip", exchange -> {
			exchange.sendResponseHeaders(200, bytes.length);
			try (var output = exchange.getResponseBody()) {
				output.write(bytes);
			}
		});
		server.start();
		try (var context = new AnnotationConfigApplicationContext()) {
			context.register(HarvestJobTestConfiguration.class, DarwinCoreArchiveHarvestingJobConfiguration.class);
			context.refresh();
			var organisations = context.getBean(OrganisationRepository.class);
			var resources = context.getBean(ResourceRepository.class);
			var taxa = context.getBean(TaxonRepository.class);
			var organisation = new Organisation();
			organisation.setIdentifier("test");
			expect(organisations.findByIdentifier(anyString())).andReturn(Optional.of(organisation)).anyTimes();
			expect(resources.findByIdentifier(anyString())).andReturn(Optional.empty()).anyTimes();
			expect(taxa.findByIdentifier(anyString())).andReturn(Optional.empty()).anyTimes();
			expect(taxa.findByIdentifierNoFlush(anyString())).andReturn(Optional.empty()).anyTimes();
			var annotations = context.getBean(AnnotationRepository.class);
			expect(annotations.save(org.easymock.EasyMock.anyObject(Annotation.class))).andReturn(null).anyTimes();
			EasyMock.replay(organisations, resources, taxa, annotations);
			var job = context.getBean(Job.class);
			var parameters = new JobParametersBuilder()
					.addString("authority.uri", "http://localhost:" + server.getAddress().getPort() + "/names.zip")
					.addString("authority.name", "test")
					.addString("authority.last.harvested", "1000")
					.addString("resource.identifier", "resource:1")
					.addString("taxon.processing.mode", "IMPORT_NAMES")
					.toJobParameters();
			var execution = new JobExecution(2L, new JobInstance(2L, job.getName()), parameters);
			job.execute(execution);
			assertEquals(BatchStatus.COMPLETED, execution.getStatus());
			assertEquals(ExitStatus.COMPLETED.getExitCode(), execution.getExitStatus().getExitCode());
			var writer = context.getBean(CollectingWriter.class);
			assertEquals(10, writer.items.size());
			var first = (org.powo.model.Taxon) writer.items.get(0);
			assertEquals("urn:lsid:ipni.org:names:28572-1", first.getIdentifier());
			assertEquals("Aa", first.getScientificName());
			assertTrue(Files.notExists(Path.of(
					execution.getExecutionContext().getString("temporary.file.name"))));
			assertTrue(Files.notExists(Path.of(
					execution.getExecutionContext().getString("unpack.directory.name"))));
			var steps = stepNames(execution);
			assertTrue(steps.contains("importCoreFile"));
			assertFalse(steps.contains("importLinksOnly"));
			EasyMock.verify(organisations, resources, taxa);
		} finally {
			server.stop(0);
		}
	}

	@Test
	public void testTaxonomyFlowInSpringContext() throws Exception {
		var bytes = new ClassPathResource("__files/sample-taxonomy.zip").getInputStream().readAllBytes();
		var server = HttpServer.create(new InetSocketAddress(0), 0);
		server.createContext("/taxonomy.zip", exchange -> {
			exchange.sendResponseHeaders(200, bytes.length);
			try (var output = exchange.getResponseBody()) {
				output.write(bytes);
			}
		});
		server.start();
		try (var context = new AnnotationConfigApplicationContext()) {
			context.register(HarvestJobTestConfiguration.class, DarwinCoreArchiveHarvestingJobConfiguration.class);
			context.refresh();
			var organisations = context.getBean(OrganisationRepository.class);
			var resources = context.getBean(ResourceRepository.class);
			var taxa = context.getBean(TaxonRepository.class);
			var taxaByIdentifier = new HashMap<String, org.powo.model.Taxon>();
			var organisation = new Organisation();
			organisation.setIdentifier("test");
			expect(organisations.findByIdentifier(anyString())).andReturn(Optional.of(organisation)).anyTimes();
			expect(resources.findByIdentifier(anyString())).andReturn(Optional.empty()).anyTimes();
			expect(taxa.findByIdentifierNoFlush(anyString())).andAnswer(() -> {
				var identifier = (String) getCurrentArguments()[0];
				return Optional.of(taxaByIdentifier.computeIfAbsent(identifier, id -> {
					var taxon = new org.powo.model.Taxon();
					taxon.setIdentifier(id);
					return taxon;
				}));
			}).anyTimes();
			expect(taxa.findByIdentifier(anyString())).andAnswer(() -> {
				var identifier = (String) getCurrentArguments()[0];
				return Optional.ofNullable(taxaByIdentifier.get(identifier));
			}).anyTimes();
			var annotations = context.getBean(AnnotationRepository.class);
			expect(annotations.save(org.easymock.EasyMock.anyObject(Annotation.class))).andReturn(null).anyTimes();
			EasyMock.replay(organisations, resources, taxa, annotations);
			var job = context.getBean(Job.class);
			var parameters = new JobParametersBuilder()
					.addString("authority.uri", "http://localhost:" + server.getAddress().getPort() + "/taxonomy.zip")
					.addString("authority.name", "test")
					.addString("authority.last.harvested", "1000")
					.addString("resource.identifier", "resource:1")
					.addString("taxon.processing.mode", "IMPORT_TAXONOMY")
					.addString("distribution.processing.mode", "SKIP_DISTRIBUTION")
					.addString("reference.processing.mode", "SKIP_REFERENCES")
					.toJobParameters();
			var execution = new JobExecution(4L, new JobInstance(4L, job.getName()), parameters);
			job.execute(execution);
			assertEquals(BatchStatus.COMPLETED, execution.getStatus());
			assertEquals(ExitStatus.COMPLETED.getExitCode(), execution.getExitStatus().getExitCode());
			var writer = context.getBean(CollectingWriter.class);
			assertEquals(7, writer.items.size());
			var first = (org.powo.model.Taxon) writer.items.get(0);
			assertEquals("urn:lsid:ipni.org:names:28572-1", first.getIdentifier());
			assertEquals("urn:lsid:ipni.org:names:30000046-2", first.getParentNameUsage().getIdentifier());
			assertTrue(first.getAuthorities().contains(organisation));
			var steps = stepNames(execution);
			assertTrue(steps.contains("importLinksOnly"));
			assertFalse(steps.contains("importCoreFile"));
			var linkStep = step(execution, "importLinksOnly");
			assertEquals(7L, linkStep.getReadCount());
			assertEquals(7L, linkStep.getWriteCount());
			var authorityStep = step(execution, "linkTaxonAuthorities");
			assertNotNull(authorityStep);
			assertEquals(7L, authorityStep.getReadCount());
			assertEquals(0L, authorityStep.getWriteCount());
			var distributionStep = step(execution, "processDistributionFile");
			assertNotNull(distributionStep);
			assertEquals(0L, distributionStep.getReadCount());
			assertEquals(0L, distributionStep.getWriteCount());
			var referenceStep = step(execution, "processReferenceFile");
			assertNotNull(referenceStep);
			assertEquals(0L, referenceStep.getReadCount());
			assertEquals(0L, referenceStep.getWriteCount());
			EasyMock.verify(organisations, resources, taxa);
		} finally {
			server.stop(0);
		}
	}

	@Test
	public void testSkippedContentTypeInSpringContext() throws Exception {
		var bytes = new ClassPathResource("__files/sample-descriptions.zip").getInputStream().readAllBytes();
		var server = HttpServer.create(new InetSocketAddress(0), 0);
		server.createContext("/descriptions.zip", exchange -> {
			exchange.sendResponseHeaders(200, bytes.length);
			try (var output = exchange.getResponseBody()) {
				output.write(bytes);
			}
		});
		server.start();
		try (var context = new AnnotationConfigApplicationContext()) {
			context.register(HarvestJobTestConfiguration.class, DarwinCoreArchiveHarvestingJobConfiguration.class);
			context.refresh();
			var organisations = context.getBean(OrganisationRepository.class);
			var resources = context.getBean(ResourceRepository.class);
			var organisation = new Organisation();
			organisation.setIdentifier("test");
			expect(organisations.findByIdentifier(anyString())).andReturn(Optional.of(organisation)).anyTimes();
			expect(resources.findByIdentifier(anyString())).andReturn(Optional.empty()).anyTimes();
			var annotations = context.getBean(AnnotationRepository.class);
			expect(annotations.save(org.easymock.EasyMock.anyObject(Annotation.class))).andReturn(null).anyTimes();
			EasyMock.replay(organisations, resources, annotations);
			var job = context.getBean(Job.class);
			var parameters = new JobParametersBuilder()
					.addString("authority.uri", "http://localhost:" + server.getAddress().getPort() + "/descriptions.zip")
					.addString("authority.name", "test")
					.addString("authority.last.harvested", "1000")
					.addString("resource.identifier", "resource:1")
					.addString("taxon.processing.mode", "SKIP_TAXA")
					.addString("description.processing.mode", "SKIP_DESCRIPTIONS")
					.toJobParameters();
			var execution = new JobExecution(5L, new JobInstance(5L, job.getName()), parameters);
			job.execute(execution);
			assertEquals(BatchStatus.COMPLETED, execution.getStatus());
			assertEquals(ExitStatus.COMPLETED.getExitCode(), execution.getExitStatus().getExitCode());
			var writer = context.getBean(CollectingWriter.class);
			assertTrue(writer.items.isEmpty());
			var steps = stepNames(execution);
			assertFalse(steps.contains("importCoreFile"));
			assertFalse(steps.contains("importLinksOnly"));
			var descriptionStep = step(execution, "processDescriptionFile");
			assertNotNull(descriptionStep);
			assertEquals(0L, descriptionStep.getReadCount());
			assertEquals(0L, descriptionStep.getWriteCount());
			var imageStep = step(execution, "processImageFile");
			assertNotNull(imageStep);
			assertEquals(0L, imageStep.getReadCount());
			assertEquals(0L, imageStep.getWriteCount());
			EasyMock.verify(organisations, resources);
		} finally {
			server.stop(0);
		}
	}

	private static Set<String> stepNames(JobExecution execution) {
		return execution.getStepExecutions().stream()
				.map(StepExecution::getStepName)
				.collect(Collectors.toSet());
	}

	private static StepExecution step(JobExecution execution, String name) {
		return execution.getStepExecutions().stream()
				.filter(stepExecution -> stepExecution.getStepName().equals(name))
				.findFirst()
				.orElse(null);
	}

}
