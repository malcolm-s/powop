package org.powo.harvest.jobconfig;

import org.powo.job.dwc.pipeline.ImportDefinition;
import org.powo.job.dwc.taxon.TaxonAuthorityProcessor;
import org.powo.job.dwc.taxon.TaxonLinkingProcessor;
import org.powo.job.dwc.taxon.TaxonMapper;
import org.powo.job.dwc.taxon.TaxonProcessor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class TaxonImportDefinitionsConfiguration {

	@Bean
	public ImportDefinition taxonImportDefinition() {
		return ImportDefinition.core("core", "importCoreFile", 10000,
				(conversionService, imagePrefix) -> new TaxonMapper(conversionService),
				session -> new TaxonProcessor(session));
	}

	@Bean
	public ImportDefinition taxonLinkImportDefinition() {
		return ImportDefinition.core("core", "importLinksOnly", 10000,
				(conversionService, imagePrefix) -> new TaxonMapper(conversionService),
				session -> new TaxonLinkingProcessor(session));
	}

	@Bean
	public ImportDefinition authorityLinkingImportDefinition() {
		return ImportDefinition.core("core", "linkTaxonAuthorities", 10000,
				(conversionService, imagePrefix) -> new TaxonMapper(conversionService),
				session -> new TaxonAuthorityProcessor(session));
	}

}
