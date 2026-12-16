package org.powo.harvest.jobconfig;

import java.io.File;
import java.util.List;

import org.powo.api.SearchableObjectService;
import org.powo.harvest.common.SolrItemReader;
import org.powo.harvest.common.StepStatusListener;
import org.powo.job.ConfigurableProcessingModeDecider;
import org.powo.job.dwc.write.DwcFieldExtractor;
import org.powo.job.dwc.write.DwcHeaderWriter;
import org.powo.job.dwc.write.NullLicenseTaxonFilter;
import org.powo.model.SearchableObject;
import org.powo.model.Taxon;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.Step;
import org.springframework.batch.core.configuration.annotation.JobBuilderFactory;
import org.springframework.batch.core.configuration.annotation.StepBuilderFactory;
import org.springframework.batch.core.configuration.annotation.StepScope;
import org.springframework.batch.core.job.builder.FlowBuilder;
import org.springframework.batch.core.job.flow.Flow;
import org.springframework.batch.item.ItemProcessor;
import org.springframework.batch.item.ItemReader;
import org.springframework.batch.item.ItemWriter;
import org.springframework.batch.item.file.FlatFileHeaderCallback;
import org.springframework.batch.item.file.FlatFileItemWriter;
import org.springframework.batch.item.file.transform.DelimitedLineAggregator;
import org.springframework.batch.item.file.transform.LineAggregator;
import org.springframework.batch.item.support.ListItemReader;
import org.springframework.batch.core.step.builder.SimpleStepBuilder;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.PropertySource;
import org.springframework.core.convert.ConversionService;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;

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
		SolrItemReader<SearchableObject> reader = new SolrItemReader<>();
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
	public NullLicenseTaxonFilter nullLicenseTaxonFilter() {
		return new NullLicenseTaxonFilter();
	}

	@Bean
	@StepScope
	public FlatFileItemWriter<Taxon> downloadTextFileWriter(
			@Qualifier("downloadFile") Resource resource,
			@Qualifier("lineAggregator") LineAggregator<Taxon> lineAggregator,
			@Qualifier("dwcHeaderWriter") FlatFileHeaderCallback headerCallback) {
		FlatFileItemWriter<Taxon> writer = new FlatFileItemWriter<>();
		writer.setResource(resource);
		writer.setLineAggregator(lineAggregator);
		writer.setHeaderCallback(headerCallback);
		return writer;
	}

	@Bean
	@StepScope
	public DwcHeaderWriter dwcHeaderWriter(
			@Value("#{jobParameters['download.taxon']}") String header,
			@Value("#{jobParameters['download.fieldsTerminatedBy']}") String delimiter) {
		DwcHeaderWriter headerWriter = new DwcHeaderWriter();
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
		DelimitedLineAggregator lineAggregator = new DelimitedLineAggregator();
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
		DwcFieldExtractor fieldExtractor = new DwcFieldExtractor();
		fieldExtractor.setNames(names);
		fieldExtractor.setQuoteCharacter(quoteCharacter);
		fieldExtractor.setExtension("Taxon");
		fieldExtractor.setConversionService(conversionService);
		return fieldExtractor;
	}

	@Bean
	public ConfigurableProcessingModeDecider downloadFormatDecider() {
		ConfigurableProcessingModeDecider decider = new ConfigurableProcessingModeDecider();
		decider.setProcessingModeKey("download.format");
		return decider;
	}

	@Bean
	public Step produceCoreFile(
			StepBuilderFactory stepBuilderFactory,
			SolrItemReader<SearchableObject> downloadItemsReader,
			NullLicenseTaxonFilter nullLicenseTaxonFilter,
			FlatFileItemWriter<Taxon> downloadTextFileWriter,
			StepStatusListener stepStatusListener) {
		SimpleStepBuilder<Object, Object> builder = stepBuilderFactory.get("produceCoreFile").<Object, Object>chunk(10);
		builder.reader((ItemReader) downloadItemsReader);
		builder.processor((ItemProcessor) nullLicenseTaxonFilter);
		builder.writer((ItemWriter) downloadTextFileWriter);
		builder.listener((Object) stepStatusListener);
		return builder.build();
	}

	@Bean
	public Step createCoreFile(
			StepBuilderFactory stepBuilderFactory,
			SolrItemReader<SearchableObject> downloadItemsReader,
			NullLicenseTaxonFilter nullLicenseTaxonFilter,
			FlatFileItemWriter<Taxon> downloadTextFileWriter,
			StepStatusListener stepStatusListener) {
		SimpleStepBuilder<Object, Object> builder = stepBuilderFactory.get("createCoreFile").<Object, Object>chunk(10);
		builder.reader((ItemReader) downloadItemsReader);
		builder.processor((ItemProcessor) nullLicenseTaxonFilter);
		builder.writer((ItemWriter) downloadTextFileWriter);
		builder.listener((Object) stepStatusListener);
		return builder.build();
	}

	@Bean
	public Job flatFileCreationJob(
			JobBuilderFactory jobBuilderFactory,
			ConfigurableProcessingModeDecider downloadFormatDecider,
			@Qualifier("createCoreFile") Step createCoreFile,
			org.powo.harvest.common.JobStatusListener jobStatusListener) {
		Flow flow = new FlowBuilder<Flow>("FlatFileCreation")
				.start(downloadFormatDecider)
				.on("taxon").to(createCoreFile)
				.on("COMPLETED").end()
				.build();
		return jobBuilderFactory.get("FlatFileCreation")
				.start(flow)
				.end()
				.listener(jobStatusListener)
				.build();
	}
}
