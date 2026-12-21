package org.powo.harvest.jobconfig;

import java.io.File;
import java.util.List;

import org.powo.api.SearchableObjectService;
import org.powo.harvest.common.SolrItemReader;
import org.powo.job.dwc.write.DwcFieldExtractor;
import org.powo.job.dwc.write.DwcHeaderWriter;
import org.powo.job.dwc.write.NullLicenseTaxonFilter;
import org.powo.model.SearchableObject;
import org.powo.model.Taxon;
import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.step.Step;
import org.springframework.batch.core.configuration.annotation.StepScope;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.infrastructure.item.ItemProcessor;
import org.springframework.batch.infrastructure.item.ItemReader;
import org.springframework.batch.infrastructure.item.ItemWriter;
import org.springframework.batch.infrastructure.item.file.FlatFileHeaderCallback;
import org.springframework.batch.infrastructure.item.file.FlatFileItemWriter;
import org.springframework.batch.infrastructure.item.file.transform.DelimitedLineAggregator;
import org.springframework.batch.infrastructure.item.file.transform.LineAggregator;
import org.springframework.batch.infrastructure.item.support.ListItemReader;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.PropertySource;
import org.springframework.core.convert.ConversionService;
import org.springframework.core.io.FileSystemResource;
import org.springframework.transaction.PlatformTransactionManager;

@Configuration
@PropertySource(value = "classpath:META-INF/spring/application.properties", ignoreResourceNotFound = true)
public class FlatFileCreatorJobConfiguration {

	@Bean
	@StepScope
	public SolrItemReader<SearchableObject> downloadItemsReader(
			@Qualifier("searchableObjectServiceImpl") SearchableObjectService service,
			@Value("#{jobParameters['download.limit']}") int maxItemCount,
			@Value("#{jobParameters['download.query']}") String queryString,
			@Value("#{jobParameters['download.sort']}") String sort,
			@Value("#{jobParameters['download.selectedFacets']}") String[] selectedFacets) {
		var reader = new SolrItemReader<SearchableObject>();
		reader.setService(service);
		reader.setPageSize(10);
		reader.setMaxItemCount(maxItemCount);
		reader.setQueryString(queryString);
		reader.setSort(sort);
		reader.setSelectedFacets(selectedFacets);
		return reader;
	}

	@Bean
	@StepScope
	public ListItemReader<Object> groupedTaxonListReader(
			@Value("#{jobExecutionContext['taxa.hierarchy.ordered']}") List<Object> list) {
		return new ListItemReader<>(list);
	}

	@Bean
	@StepScope
	public FlatFileItemWriter<Taxon> downloadTextFileWriter(
			@Qualifier("downloadFile") FileSystemResource resource,
			@Qualifier("lineAggregator") LineAggregator<Taxon> lineAggregator,
			@Qualifier("dwcHeaderWriter") FlatFileHeaderCallback headerCallback) {
		var writer = new FlatFileItemWriter<Taxon>(lineAggregator);
		writer.setResource(resource);
		writer.setHeaderCallback(headerCallback);
		return writer;
	}

	@Bean
	@StepScope
	public DwcHeaderWriter dwcHeaderWriter(
			@Value("#{jobParameters['download.taxon']}") String header,
			@Value("#{jobParameters['download.fieldsTerminatedBy']}") String delimiter) {
		var headerWriter = new DwcHeaderWriter();
		headerWriter.setHeader(header);
		headerWriter.setDelimiter(delimiter);
		return headerWriter;
	}

	@Bean
	@StepScope
	public FileSystemResource downloadFile(
			@Value("${harvester.output.directory}") String outputDirectory,
			@Value("#{jobParameters['download.file']}") String fileName) {
		return new FileSystemResource(new File(outputDirectory, fileName));
	}

	@Bean
	@StepScope
	public DelimitedLineAggregator lineAggregator(
			@Value("#{jobParameters['download.fieldsTerminatedBy']}") String delimiter,
			@Qualifier("dwcFieldExtractor") DwcFieldExtractor fieldExtractor) {
		var lineAggregator = new DelimitedLineAggregator();
		lineAggregator.setDelimiter(delimiter);
		lineAggregator.setFieldExtractor(fieldExtractor);
		return lineAggregator;
	}

	@Bean
	@StepScope
	public DwcFieldExtractor dwcFieldExtractor(
			@Value("#{jobParameters['download.taxon']}") String[] names,
			@Value("#{jobParameters['download.fieldsEnclosedBy']}") Character quoteCharacter,
			@Qualifier("conversionService") ConversionService conversionService) {
		var fieldExtractor = new DwcFieldExtractor();
		fieldExtractor.setNames(names);
		fieldExtractor.setQuoteCharacter(quoteCharacter);
		fieldExtractor.setExtension("Taxon");
		fieldExtractor.setConversionService(conversionService);
		return fieldExtractor;
	}


	@Bean
	public Step produceCoreFile(
			JobRepository jobRepository,
			PlatformTransactionManager transactionManager,
			SolrItemReader<SearchableObject> downloadItemsReader,
			NullLicenseTaxonFilter nullLicenseTaxonFilter,
			FlatFileItemWriter<Taxon> downloadTextFileWriter) {
		var builder = new StepBuilder("produceCoreFile", jobRepository).<Object, Object>chunk(10, transactionManager);
		builder.reader((ItemReader) downloadItemsReader);
		builder.processor((ItemProcessor) nullLicenseTaxonFilter);
		builder.writer((ItemWriter) downloadTextFileWriter);
		return builder.build();
	}

	@Bean
	public Step createCoreFile(
			JobRepository jobRepository,
			PlatformTransactionManager transactionManager,
			SolrItemReader<SearchableObject> downloadItemsReader,
			NullLicenseTaxonFilter nullLicenseTaxonFilter,
			FlatFileItemWriter<Taxon> downloadTextFileWriter) {
		var builder = new StepBuilder("createCoreFile", jobRepository).<Object, Object>chunk(10, transactionManager);
		builder.reader((ItemReader) downloadItemsReader);
		builder.processor((ItemProcessor) nullLicenseTaxonFilter);
		builder.writer((ItemWriter) downloadTextFileWriter);
		return builder.build();
	}

	@Bean
	public Job flatFileCreationJob(
			JobRepository jobRepository,
			@Qualifier("createCoreFile") Step createCoreFile) {
		var job = new FlatFileCreationJob(createCoreFile);
		job.setJobRepository(jobRepository);
		return job;
	}
}
