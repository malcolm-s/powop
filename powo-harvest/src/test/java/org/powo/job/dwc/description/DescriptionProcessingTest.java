package org.powo.job.dwc.description;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Optional;

import com.google.common.collect.Sets;

import org.easymock.EasyMock;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.powo.job.dwc.pipeline.ImportSession;
import org.powo.job.dwc.pipeline.OwnedRecordProcessor;
import org.powo.model.Description;
import org.powo.model.Taxon;
import org.powo.model.constants.DescriptionType;
import org.powo.model.registry.Organisation;
import org.powo.persistence.repository.DescriptionRepository;
import org.powo.persistence.repository.ImageRepository;
import org.powo.persistence.repository.OrganisationRepository;
import org.powo.persistence.repository.ReferenceRepository;
import org.powo.persistence.repository.ResourceRepository;
import org.powo.persistence.repository.TaxonRepository;
import org.springframework.batch.core.job.JobExecution;
import org.springframework.batch.core.job.JobInstance;
import org.springframework.batch.core.job.parameters.JobParametersBuilder;
import org.springframework.batch.core.step.StepExecution;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

public class DescriptionProcessingTest {

	private Organisation source = new Organisation();

	private OrganisationRepository organisationRepository;

	private TaxonRepository taxonRepository;

	private DescriptionRepository descriptionRepository;

	private ReferenceRepository referenceRepository;

	private ImportSession session;

	private OwnedRecordProcessor<Description, DescriptionRecord> processor;

	@BeforeEach
	public void setUp() {
		organisationRepository = EasyMock.createMock(OrganisationRepository.class);
		taxonRepository = EasyMock.createMock(TaxonRepository.class);
		descriptionRepository = EasyMock.createMock(DescriptionRepository.class);
		referenceRepository = EasyMock.createMock(ReferenceRepository.class);
		var resourceRepository = (ResourceRepository) EasyMock.createMock(ResourceRepository.class);
		var imageRepository = (ImageRepository) EasyMock.createMock(ImageRepository.class);
		var validatorFactory = new LocalValidatorFactoryBean();
		validatorFactory.afterPropertiesSet();

		source.setIdentifier("test source");
		var parameters = new JobParametersBuilder().addString("authority.name", "test source").toJobParameters();
		var stepExecution = new StepExecution("processDescriptionFile",
				new JobExecution(1L, new JobInstance(1L, "testjob"), parameters));
		session = new ImportSession(stepExecution, organisationRepository, resourceRepository, taxonRepository,
				referenceRepository, imageRepository, validatorFactory.getValidator());
		processor = new OwnedRecordProcessor<>(session,
				new DescriptionHandler(session, descriptionRepository));
	}

	@Test
	public void testProcessNewDescription() throws Exception {
		var record = new DescriptionRecord();
		record.setIdentifier("desc:identifier");
		record.setTaxonIdentifier("taxon:identifier");
		record.setTypes(Sets.newTreeSet(List.of(DescriptionType.use)));
		record.setDescription("This plant is used in a test");

		var prevAuthority = new Organisation();
		prevAuthority.setIdentifier("prev authority");

		var taxon = new Taxon();
		taxon.setId(0L);
		taxon.setIdentifier("taxon:identifier");
		taxon.setFamily("Araceae");
		taxon.setAuthorities(Sets.newHashSet(prevAuthority));

		EasyMock.expect(organisationRepository.findByIdentifier("test source")).andReturn(Optional.of(source));
		EasyMock.expect(taxonRepository.findByIdentifier("taxon:identifier")).andReturn(Optional.of(taxon));
		EasyMock.expect(descriptionRepository.findByIdentifier("desc:identifier")).andReturn(Optional.empty());
		EasyMock.replay(organisationRepository, taxonRepository, descriptionRepository);
		var result = processor.process(record);
		EasyMock.verify(organisationRepository, taxonRepository, descriptionRepository);
		assertEquals(Sets.newHashSet(source, prevAuthority), taxon.getAuthorities());
		assertEquals(source, result.getAuthority());
		assertEquals(taxon, result.getTaxon());
	}

}
