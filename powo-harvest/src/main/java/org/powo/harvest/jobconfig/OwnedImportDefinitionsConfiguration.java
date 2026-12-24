package org.powo.harvest.jobconfig;

import org.powo.job.dwc.description.DescriptionHandler;
import org.powo.job.dwc.description.DescriptionMapper;
import org.powo.job.dwc.distribution.DistributionHandler;
import org.powo.job.dwc.distribution.DistributionMapper;
import org.powo.job.dwc.identifier.IdentifierHandler;
import org.powo.job.dwc.identifier.IdentifierMapper;
import org.powo.job.dwc.identification.IdentificationHandler;
import org.powo.job.dwc.identification.IdentificationMapper;
import org.powo.job.dwc.measurementorfact.MeasurementOrFactHandler;
import org.powo.job.dwc.measurementorfact.MeasurementOrFactMapper;
import org.powo.job.dwc.pipeline.ImportDefinition;
import org.powo.job.dwc.pipeline.OwnedRecordProcessor;
import org.powo.job.dwc.vernacularname.VernacularNameHandler;
import org.powo.job.dwc.vernacularname.VernacularNameMapper;
import org.powo.model.constants.ContentType;
import org.powo.persistence.repository.DescriptionRepository;
import org.powo.persistence.repository.DistributionRepository;
import org.powo.persistence.repository.IdentifierRepository;
import org.powo.persistence.repository.IdentificationRepository;
import org.powo.persistence.repository.MeasurementOrFactRepository;
import org.powo.persistence.repository.VernacularNameRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OwnedImportDefinitionsConfiguration {

	@Bean
	public ImportDefinition descriptionImportDefinition(DescriptionRepository descriptions) {
		return ImportDefinition.extension(ContentType.Description, "description", "processDescriptionFile", 1, 50000,
				(conversionService, imagePrefix) -> new DescriptionMapper(conversionService),
				session -> new OwnedRecordProcessor<>(session, new DescriptionHandler(session, descriptions)));
	}

	@Bean
	public ImportDefinition identifierImportDefinition(IdentifierRepository identifiers) {
		return ImportDefinition.extension(ContentType.Identifier, "identifier", "processIdentifierFile", 5, 10000,
				(conversionService, imagePrefix) -> new IdentifierMapper(),
				session -> new OwnedRecordProcessor<>(session, new IdentifierHandler(identifiers)));
	}

	@Bean
	public ImportDefinition identificationImportDefinition(IdentificationRepository identifications) {
		return ImportDefinition.extension(ContentType.Identification, "identification", "processIdentificationFile", 6,
				10000, (conversionService, imagePrefix) -> new IdentificationMapper(conversionService),
				session -> new OwnedRecordProcessor<>(session, new IdentificationHandler(identifications)));
	}

	@Bean
	public ImportDefinition distributionImportDefinition(DistributionRepository distributions) {
		return ImportDefinition.extension(ContentType.Distribution, "distribution", "processDistributionFile", 7,
				10000, (conversionService, imagePrefix) -> new DistributionMapper(conversionService),
				session -> new OwnedRecordProcessor<>(session, new DistributionHandler(session, distributions)));
	}

	@Bean
	public ImportDefinition measurementOrFactImportDefinition(MeasurementOrFactRepository measurements) {
		return ImportDefinition.extension(ContentType.MeasurementOrFact, "measurementOrFact",
				"processMeasurementOrFactFile", 8, 10000,
				(conversionService, imagePrefix) -> new MeasurementOrFactMapper(conversionService),
				session -> new OwnedRecordProcessor<>(session,
						new MeasurementOrFactHandler(session, measurements)));
	}

	@Bean
	public ImportDefinition vernacularNameImportDefinition(VernacularNameRepository vernacularNames) {
		return ImportDefinition.extension(ContentType.VernacularName, "vernacularName",
				"processVernacularNameFile", 9, 10000,
				(conversionService, imagePrefix) -> new VernacularNameMapper(conversionService),
				session -> new OwnedRecordProcessor<>(session,
						new VernacularNameHandler(session, vernacularNames)));
	}

}
