package org.powo.harvest.boot;

import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.Properties;
import java.util.Set;

import javax.sql.DataSource;

import org.apache.commons.dbcp2.BasicDataSource;
import org.apache.solr.client.solrj.SolrClient;
import org.apache.solr.client.solrj.impl.HttpSolrClient;
import org.gbif.ecat.parser.NameParser;
import org.powo.api.job.JobStatusNotifier;
import org.powo.harvest.common.CompositeJobStatusListener;
import org.powo.harvest.common.GetResourceClient;
import org.powo.harvest.common.JobSequenceListener;
import org.powo.harvest.common.JobStatusListener;
import org.powo.harvest.common.JobStatusNotifierImpl;
import org.powo.harvest.common.NotifyingJobStatusListener;
import org.powo.harvest.common.StepStatusListener;
import org.powo.model.Annotation;
import org.powo.model.Concept;
import org.powo.model.Description;
import org.powo.model.Distribution;
import org.powo.model.Identification;
import org.powo.model.Identifier;
import org.powo.model.Image;
import org.powo.model.JobConfiguration;
import org.powo.model.JobList;
import org.powo.model.MeasurementOrFact;
import org.powo.model.Place;
import org.powo.model.Reference;
import org.powo.model.Taxon;
import org.powo.model.TypeAndSpecimen;
import org.powo.model.VernacularName;
import org.powo.model.convert.DescriptionTypeConverter;
import org.powo.model.convert.DescriptionTypeSetConverter;
import org.powo.model.convert.EstablishmentMeansConverter;
import org.powo.model.convert.FileConverter;
import org.powo.model.convert.IsoDateTimeToStringConverter;
import org.powo.model.convert.LocationToStringConverter;
import org.powo.model.convert.MediaFormatConverter;
import org.powo.model.convert.MultimediaToImageConverter;
import org.powo.model.convert.NomenclaturalCodeConverter;
import org.powo.model.convert.NomenclaturalCodeToStringConverter;
import org.powo.model.convert.NomenclaturalStatusConverter;
import org.powo.model.convert.NomenclaturalStatusToStringConverter;
import org.powo.model.convert.OccurrenceStatusConverter;
import org.powo.model.convert.RankConverter;
import org.powo.model.convert.RankToStringConverter;
import org.powo.model.convert.ReferenceToStringConverter;
import org.powo.model.convert.ReferenceTypeConverter;
import org.powo.model.convert.StringToConceptTermConverter;
import org.powo.model.convert.StringToIsoDateTimeConverter;
import org.powo.model.convert.StringToLocationConverter;
import org.powo.model.convert.StringToMediaTypeConverter;
import org.powo.model.convert.TaxonomicStatusConverter;
import org.powo.model.convert.TaxonomicStatusToStringConverter;
import org.powo.model.convert.TypeStatusConverter;
import org.powo.model.marshall.json.CustomObjectMapperFactory;
import org.powo.model.registry.Organisation;
import org.powo.model.registry.Resource;
import org.powo.persistence.hibernate.SolrIndexingInterceptor;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.DependsOn;
import org.springframework.context.annotation.FilterType;
import org.springframework.context.annotation.Primary;
import org.springframework.context.annotation.PropertySource;
import org.springframework.context.annotation.PropertySources;
import org.springframework.context.support.ConversionServiceFactoryBean;
import org.springframework.context.support.PropertySourcesPlaceholderConfigurer;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.orm.hibernate5.HibernateTransactionManager;
import org.springframework.orm.hibernate5.LocalSessionFactoryBean;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.transaction.annotation.EnableTransactionManagement;

import liquibase.integration.spring.SpringLiquibase;

@Configuration
@EnableTransactionManagement
@EnableScheduling
@PropertySources({
		@PropertySource(value = "classpath:META-INF/spring/application.properties"),
		@PropertySource(value = "classpath:META-INF/spring/test.properties", ignoreResourceNotFound = true)
})
@ComponentScan(basePackages = "org.powo", excludeFilters = {
		@ComponentScan.Filter(type = FilterType.REGEX, pattern = "org\\.powo\\.harvest\\.boot\\..*"),
		@ComponentScan.Filter(type = FilterType.REGEX, pattern = "org\\.powo\\.harvest\\.jobconfig\\..*")
})
public class HarvestConfiguration {

	@Bean
	public static PropertySourcesPlaceholderConfigurer propertySourcesPlaceholderConfigurer() {
		return new PropertySourcesPlaceholderConfigurer();
	}

	@Bean
	public org.springframework.validation.beanvalidation.LocalValidatorFactoryBean globalValidator() {
		return new org.springframework.validation.beanvalidation.LocalValidatorFactoryBean();
	}

	@Bean
	public GetResourceClient getResourceClient() {
		return new GetResourceClient();
	}

	@Bean
	public SimpleClientHttpRequestFactory requestFactory() {
		return new SimpleClientHttpRequestFactory();
	}

	@Bean
	public ConversionServiceFactoryBean conversionService() {
		Set<Object> converters = new LinkedHashSet<>();
		converters.add(new StringToIsoDateTimeConverter());
		converters.add(new IsoDateTimeToStringConverter());
		converters.add(new RankConverter());
		converters.add(new RankToStringConverter());
		converters.add(new EstablishmentMeansConverter());
		converters.add(new OccurrenceStatusConverter());
		converters.add(new NomenclaturalCodeConverter());
		converters.add(new NomenclaturalCodeToStringConverter());
		converters.add(new NomenclaturalStatusConverter());
		converters.add(new NomenclaturalStatusToStringConverter());
		converters.add(new ReferenceTypeConverter());
		converters.add(new TaxonomicStatusConverter());
		converters.add(new TaxonomicStatusToStringConverter());
		converters.add(new StringToLocationConverter());
		converters.add(new LocationToStringConverter());
		converters.add(new StringToLocationConverter());
		converters.add(new DescriptionTypeConverter());
		converters.add(new DescriptionTypeSetConverter());
		converters.add(new MediaFormatConverter());
		converters.add(new TypeStatusConverter());
		converters.add(new StringToConceptTermConverter());
		converters.add(new ReferenceToStringConverter());
		converters.add(new MultimediaToImageConverter());
		converters.add(new StringToMediaTypeConverter());
		converters.add(new FileConverter());

		ConversionServiceFactoryBean conversionService = new ConversionServiceFactoryBean();
		conversionService.setConverters(converters);
		return conversionService;
	}

	@Bean
	public HibernateTransactionManager transactionManager(org.hibernate.SessionFactory sessionFactory) {
		HibernateTransactionManager transactionManager = new HibernateTransactionManager();
		transactionManager.setSessionFactory(sessionFactory);
		return transactionManager;
	}

	@Bean
	public SolrIndexingInterceptor solrIndexingInterceptor(SolrClient solrClient) {
		SolrIndexingInterceptor interceptor = new SolrIndexingInterceptor();
		interceptor.setSolrClient(solrClient);
		return interceptor;
	}

	@Bean(name = "sessionFactory")
	@DependsOn("springLiquibase")
	public LocalSessionFactoryBean sessionFactory(
			DataSource dataSource,
			@Value("${liquibase.default.schema.name}") String defaultSchema) {
		LocalSessionFactoryBean sessionFactory = new LocalSessionFactoryBean();
		sessionFactory.setDataSource(dataSource);

		Properties hibernateProperties = new Properties();
		hibernateProperties.setProperty("hibernate.hbm2ddl.auto", "none");
		hibernateProperties.setProperty("hibernate.validator.autoregister_listeners", "false");
		hibernateProperties.setProperty("hibernate.default_schema", defaultSchema);
		hibernateProperties.setProperty("hibernate.generate_statistics", "false");
		hibernateProperties.setProperty("hibernate.jdbc.time_zone", "UTC");
		hibernateProperties.setProperty("hibernate.jdbc.batch_size", "5000");
		hibernateProperties.setProperty("hibernate.order_inserts", "true");
		hibernateProperties.setProperty("hibernate.order_updates", "true");
		sessionFactory.setHibernateProperties(hibernateProperties);

		sessionFactory.setAnnotatedPackages("org.powo.model");
		sessionFactory.setAnnotatedClasses(
				Annotation.class,
				Concept.class,
				Description.class,
				Distribution.class,
				Identification.class,
				Identifier.class,
				Image.class,
				JobConfiguration.class,
				JobList.class,
				MeasurementOrFact.class,
				Place.class,
				Reference.class,
				Taxon.class,
				TypeAndSpecimen.class,
				VernacularName.class,
				Organisation.class,
				Resource.class);
		return sessionFactory;
	}

	@Bean
	public HttpSolrClient solrClient(@Value("${solr.url}") String solrUrl) {
		return new HttpSolrClient.Builder(solrUrl).build();
	}

	@Bean
	public SpringLiquibase springLiquibase(
			DataSource dataSource,
			@Value("${liquibase.changelog}") String changelog,
			@Value("${liquibase.drop.database.first}") boolean dropFirst) {
		SpringLiquibase springLiquibase = new SpringLiquibase();
		springLiquibase.setDataSource(dataSource);
		springLiquibase.setChangeLog("classpath:" + changelog);
		springLiquibase.setDropFirst(dropFirst);
		return springLiquibase;
	}

	@Bean(name = "dataSource", destroyMethod = "close")
	public BasicDataSource dataSource(
			@Value("${jdbc.driver.classname}") String driverClassName,
			@Value("${jdbc.driver.url}") String url,
			@Value("${jdbc.driver.username}") String username,
			@Value("${jdbc.driver.password}") String password) {
		BasicDataSource dataSource = new BasicDataSource();
		dataSource.setDriverClassName(driverClassName);
		dataSource.setUrl(url);
		dataSource.setUsername(username);
		dataSource.setPassword(password);
		dataSource.setValidationQuery("SELECT 1");
		return dataSource;
	}

	@Bean
	public NameParser nameParser() {
		return new NameParser();
	}

	@Bean(name = "objectMapper")
	public CustomObjectMapperFactory objectMapper() {
		return new CustomObjectMapperFactory();
	}

	@Bean
	public NotifyingJobStatusListener notifyingJobStatusListener() {
		return new NotifyingJobStatusListener();
	}

	@Bean
	public StepStatusListener stepStatusListener() {
		return new StepStatusListener();
	}

	@Bean
	public CompositeJobStatusListener compositeJobListener(
			NotifyingJobStatusListener notifyingJobStatusListener,
			JobStatusListener jobStatusListener) {
		CompositeJobStatusListener compositeJobListener = new CompositeJobStatusListener();
		compositeJobListener.setJobListeners(Arrays.asList(notifyingJobStatusListener, jobStatusListener));
		return compositeJobListener;
	}

	@Bean
	public JobSequenceListener jobSequenceListener() {
		return new JobSequenceListener();
	}

	@Bean
	public JobStatusListener jobStatusListener(@Qualifier("jobStatusNotifier") JobStatusNotifier jobStatusNotifier) {
		JobStatusListener jobStatusListener = new JobStatusListener();
		jobStatusListener.setJobStatusNotifier(jobStatusNotifier);
		return jobStatusListener;
	}

	@Bean(name = "jobStatusNotifier")
	@Primary
	public JobStatusNotifierImpl jobStatusNotifier() {
		return new JobStatusNotifierImpl();
	}
}
