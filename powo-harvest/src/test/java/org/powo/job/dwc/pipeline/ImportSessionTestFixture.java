package org.powo.job.dwc.pipeline;

import java.util.Optional;

import jakarta.validation.Validator;

import org.easymock.EasyMock;
import org.easymock.IExpectationSetters;
import org.powo.model.registry.Organisation;
import org.powo.model.registry.Resource;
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

/**
 * Builds an ImportSession with mocked repositories and a step execution.
 */
public final class ImportSessionTestFixture {

	public static final String SOURCE_IDENTIFIER = "test source";

	public final Organisation source = new Organisation();

	public final OrganisationRepository organisations;

	public final ResourceRepository resources;

	public final TaxonRepository taxa;

	public final ReferenceRepository references;

	public final ImageRepository images;

	public final Validator validator;

	public final StepExecution stepExecution;

	public final ImportSession session;

	public ImportSessionTestFixture(String... parameters) {
		source.setIdentifier(SOURCE_IDENTIFIER);
		organisations = EasyMock.createMock(OrganisationRepository.class);
		resources = EasyMock.createMock(ResourceRepository.class);
		taxa = EasyMock.createMock(TaxonRepository.class);
		references = EasyMock.createMock(ReferenceRepository.class);
		images = EasyMock.createMock(ImageRepository.class);
		var validatorFactory = new LocalValidatorFactoryBean();
		validatorFactory.afterPropertiesSet();
		validator = validatorFactory.getValidator();
		var builder = new JobParametersBuilder().addString("authority.name", SOURCE_IDENTIFIER);
		for (var i = 0; i + 1 < parameters.length; i += 2) {
			builder.addString(parameters[i], parameters[i + 1]);
		}
		var jobExecution = new JobExecution(1L, new JobInstance(1L, "testjob"), builder.toJobParameters());
		stepExecution = new StepExecution("testStep", jobExecution);
		session = new ImportSession(stepExecution, organisations, resources, taxa, references, images, validator);
	}

	public IExpectationSetters<Optional<Organisation>> expectSource() {
		return EasyMock.expect(organisations.findByIdentifier(SOURCE_IDENTIFIER)).andReturn(Optional.of(source));
	}

	public void replay() {
		EasyMock.replay(organisations, resources, taxa, references, images);
	}

	public void verify() {
		EasyMock.verify(organisations, resources, taxa, references, images);
	}

	public Resource resource(String identifier) {
		var resource = new Resource();
		resource.setIdentifier(identifier);
		return resource;
	}

	public Organisation otherOrganisation(String identifier) {
		var organisation = new Organisation();
		organisation.setIdentifier(identifier);
		return organisation;
	}

}
