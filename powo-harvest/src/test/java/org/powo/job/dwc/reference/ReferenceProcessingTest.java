package org.powo.job.dwc.reference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.Optional;

import com.google.common.collect.Sets;

import org.easymock.EasyMock;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.powo.job.dwc.pipeline.ImportSession;
import org.powo.job.dwc.pipeline.NonOwnedRecordProcessor;
import org.powo.model.Reference;
import org.powo.model.Taxon;
import org.powo.model.constants.ReferenceType;
import org.powo.model.registry.Organisation;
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

public class ReferenceProcessingTest {

	private Organisation source = new Organisation();

	private OrganisationRepository organisationRepository;

	private TaxonRepository taxonRepository;

	private ReferenceRepository referenceRepository;

	private ImportSession session;

	private NonOwnedRecordProcessor<Reference, ReferenceRecord> processor;

	@BeforeEach
	public void setUp() {
		organisationRepository = EasyMock.createMock(OrganisationRepository.class);
		taxonRepository = EasyMock.createMock(TaxonRepository.class);
		referenceRepository = EasyMock.createMock(ReferenceRepository.class);
		var resourceRepository = (ResourceRepository) EasyMock.createMock(ResourceRepository.class);
		var imageRepository = (ImageRepository) EasyMock.createMock(ImageRepository.class);
		var validatorFactory = new LocalValidatorFactoryBean();
		validatorFactory.afterPropertiesSet();

		source.setIdentifier("test source");
		var parameters = new JobParametersBuilder().addString("authority.name", "test source").toJobParameters();
		var stepExecution = new StepExecution("processReferenceFile",
				new JobExecution(1L, new JobInstance(1L, "testjob"), parameters));
		session = new ImportSession(stepExecution, organisationRepository, resourceRepository, taxonRepository,
				referenceRepository, imageRepository, validatorFactory.getValidator());
		processor = new NonOwnedRecordProcessor<>(session, new ReferenceHandler(referenceRepository));
	}

	@Test
	public void testProcessNewReference() throws Exception {
		var record = new ReferenceRecord();
		var prevAuthority = new Organisation();
		prevAuthority.setIdentifier("prev authority");
		var taxon = new Taxon();
		taxon.setId(0L);
		taxon.setIdentifier("identifier");
		taxon.setFamily("Araceae");
		taxon.setAuthorities(Sets.newHashSet(prevAuthority));

		record.getTaxonIdentifiers().add("identifier");
		record.setType(ReferenceType.publication);
		record.setIdentifier("http://build.e-monocot.org/test/test.pdf");

		EasyMock.expect(organisationRepository.findByIdentifier("test source")).andReturn(Optional.of(source));
		EasyMock.expect(taxonRepository.findByIdentifierNoFlush("identifier")).andReturn(Optional.of(taxon));
		EasyMock.expect(referenceRepository.findByIdentifierNoFlush("http://build.e-monocot.org/test/test.pdf"))
				.andReturn(Optional.empty());
		EasyMock.replay(referenceRepository, organisationRepository, taxonRepository);
		var result = processor.process(record);
		EasyMock.verify(referenceRepository, organisationRepository, taxonRepository);
		assertEquals(Sets.newHashSet(taxon), result.getTaxa());
		assertEquals(result, session.lookup(ReferenceRecord.class, result.getIdentifier()));
		assertEquals(Sets.newHashSet(source, prevAuthority), taxon.getAuthorities());
		assertEquals(source, result.getAuthority());
	}

	@Test
	public void testProcessBoundReferenceWithNewTaxon() throws Exception {
		var existingReference = new Reference();
		var taxon = new Taxon();
		taxon.setId(0L);
		taxon.setIdentifier("identifier");
		taxon.setFamily("Araceae");
		existingReference.getTaxa().add(taxon);
		existingReference.setType(ReferenceType.publication);
		existingReference.setIdentifier("http://build.e-monocot.org/test/test.pdf");
		existingReference.setAuthority(source);

		var record = new ReferenceRecord();
		var newTaxon = new Taxon();
		newTaxon.setId(1L);
		newTaxon.setIdentifier("newidentifier");
		newTaxon.setFamily("Araceae");
		record.getTaxonIdentifiers().add("newidentifier");
		record.setType(ReferenceType.publication);
		record.setIdentifier("http://build.e-monocot.org/test/test.pdf");

		session.store(ReferenceRecord.class, existingReference.getIdentifier(), existingReference);

		EasyMock.expect(organisationRepository.findByIdentifier("test source")).andReturn(Optional.of(source));
		EasyMock.expect(taxonRepository.findByIdentifierNoFlush("newidentifier")).andReturn(Optional.of(newTaxon));
		EasyMock.replay(referenceRepository, organisationRepository, taxonRepository);
		var result = processor.process(record);
		EasyMock.verify(referenceRepository, organisationRepository, taxonRepository);
		assertNull(result);
		assertEquals(Sets.newHashSet(taxon, newTaxon), existingReference.getTaxa());
		assertEquals(Sets.newHashSet(source), newTaxon.getAuthorities());
	}

	@Test
	public void testProcessPersistedReferenceWithNewTaxon() throws Exception {
		var existingReference = new Reference();
		var taxon = new Taxon();
		taxon.setId(0L);
		taxon.setIdentifier("identifier");
		taxon.setFamily("Araceae");
		existingReference.getTaxa().add(taxon);
		existingReference.setType(ReferenceType.publication);
		existingReference.setIdentifier("http://build.e-monocot.org/test/test.pdf");
		existingReference.setAuthority(source);

		var record = new ReferenceRecord();
		var newTaxon = new Taxon();
		newTaxon.setId(1L);
		newTaxon.setIdentifier("newidentifier");
		newTaxon.setFamily("Araceae");
		record.getTaxonIdentifiers().add("newidentifier");
		record.setType(ReferenceType.publication);
		record.setIdentifier("http://build.e-monocot.org/test/test.pdf");

		EasyMock.expect(organisationRepository.findByIdentifier("test source")).andReturn(Optional.of(source));
		EasyMock.expect(taxonRepository.findByIdentifierNoFlush("newidentifier")).andReturn(Optional.of(newTaxon));
		EasyMock.expect(referenceRepository.findByIdentifierNoFlush("http://build.e-monocot.org/test/test.pdf"))
				.andReturn(Optional.of(existingReference));
		EasyMock.replay(referenceRepository, organisationRepository, taxonRepository);
		processor.process(record);
		EasyMock.verify(referenceRepository, organisationRepository, taxonRepository);
		assertEquals(Sets.newHashSet(taxon, newTaxon), existingReference.getTaxa());
		assertEquals(Sets.newHashSet(source), newTaxon.getAuthorities());
	}

}
