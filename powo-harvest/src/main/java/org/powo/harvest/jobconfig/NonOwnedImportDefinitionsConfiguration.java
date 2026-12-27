package org.powo.harvest.jobconfig;

import org.powo.job.dwc.concept.ConceptHandler;
import org.powo.job.dwc.concept.ConceptMapper;
import org.powo.job.dwc.image.ImageHandler;
import org.powo.job.dwc.image.ImageMapper;
import org.powo.job.dwc.pipeline.ImportDefinition;
import org.powo.job.dwc.pipeline.NonOwnedRecordProcessor;
import org.powo.job.dwc.reference.ReferenceMapper;
import org.powo.job.dwc.reference.ReferenceProcessor;
import org.powo.job.dwc.typeandspecimen.TypeAndSpecimenHandler;
import org.powo.job.dwc.typeandspecimen.TypeAndSpecimenMapper;
import org.powo.model.constants.ContentType;
import org.powo.persistence.repository.ConceptRepository;
import org.powo.persistence.repository.ImageRepository;
import org.powo.persistence.repository.ReferenceRepository;
import org.powo.persistence.repository.TypeAndSpecimenRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class NonOwnedImportDefinitionsConfiguration {

	@Bean
	public ImportDefinition conceptImportDefinition(ConceptRepository concepts) {
		return ImportDefinition.extension(ContentType.Concept, "term", "processTermFile", 2, 10000,
				(conversionService, imagePrefix) -> new ConceptMapper(),
				context -> new NonOwnedRecordProcessor<>(context, new ConceptHandler(context, concepts)));
	}

	@Bean
	public ImportDefinition imageImportDefinition(ImageRepository images) {
		return ImportDefinition.extension(ContentType.Image, "image", "processImageFile", 3, 10000,
				(conversionService, imagePrefix) -> new ImageMapper(conversionService, imagePrefix),
				context -> new NonOwnedRecordProcessor<>(context, new ImageHandler(context, images)));
	}

	@Bean
	public ImportDefinition referenceImportDefinition(ReferenceRepository references) {
		return ImportDefinition.extension(ContentType.Reference, "reference", "processReferenceFile", 4, 10000,
				(conversionService, imagePrefix) -> new ReferenceMapper(conversionService),
				context -> new ReferenceProcessor(context, references));
	}

	@Bean
	public ImportDefinition typeAndSpecimenImportDefinition(TypeAndSpecimenRepository types) {
		return ImportDefinition.extension(ContentType.TypeAndSpecimen, "typeAndSpecimen",
				"processTypeAndSpecimenFile", 10, 10000,
				(conversionService, imagePrefix) -> new TypeAndSpecimenMapper(conversionService),
				context -> new NonOwnedRecordProcessor<>(context, new TypeAndSpecimenHandler(types)));
	}

}
