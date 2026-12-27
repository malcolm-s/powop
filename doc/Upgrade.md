# Upgrade map: Java, Spring Boot and templates

## Summary

Status on 22 December 2026: the platform is upgraded to Spring Boot 4.2.1 and uses Spring Data JPA for data access.
The platform now uses Java 17, Spring Boot 4.2.1, Tomcat 11.0, Jakarta EE 6.1, Hibernate 7.4, Spring Data JPA, Spring Security 7.2, Spring Batch 6.1, Liquibase 5.0, Jackson 3.1 and Handlebars 4.6.1 with GeoTools 35.3 and JTS 1.20.
SolrJ stays at 8.11.2. The portal uses JTE for the browse page and keeps Handlebars for its other views.
The database starts clean, so the Batch 6 MariaDB sequences and the entity sequences are written into the base Liquibase schema.

The branch first implemented the Java 17 and Spring Boot 3.5.16 checkpoint, then continued to Spring Boot 4.2.1.
Spring Boot 4 still requires Java 17.
It adds Spring Framework 7, Hibernate 7, Spring Batch 6, Spring Security 7, Tomcat 11, Liquibase 5 and Jackson 3.
Spring Boot 3.5.16 was the last free release of the 3.5 line, and its free support ended on 30 June 2026.
The team chose the direct Boot 4 move to get a supported runtime.
This note keeps the comparison with the Boot 2 to Boot 3 steps and adds the Boot 4 decisions below.
The JTE admin pages are now in place in harvest.

## Spring Boot 4.2.1 changes

- Jackson 3: move code to `tools.jackson.*`, build mappers with `JsonMapper.builder()`, and use `ValueSerializer`, `ValueDeserializer`, `KeyDeserializer`, `SerializationContext` and `DatabindException`.
- Jackson 3 removed features: use `Separators` for the configuration export pretty printer, `writeStringProperty` in `TaxonSerializer`, and `VisibilityChecker` instead of `MapperFeature.AUTO_DETECT_*` in `Bibliography`.
- Hibernate 7: replace `@Where` with `@SQLRestriction`. Replace the removed Hibernate `SAVE_UPDATE` and `DELETE` cascades with `PERSIST`, `MERGE` and `REMOVE`. Services use Spring Data repository `save`, which persists a new object and merges a detached object.
- Data access: delete the custom DAO layer, the persisted-service helpers and the custom Hibernate deletion writers. Spring Data JPA repositories in `org.powo.persistence.repository` replace them. Use built-in repository methods and `Example` queries where possible. `Service` has no fetch, update, saveOrUpdate, merge or refresh methods. Solr query logic is in `SolrSearchService` and `SolrSearchSupport`.
- JPA setup: use `LocalContainerEntityManagerFactoryBean`, `JpaTransactionManager`, a shared `EntityManager` and Spring's `OpenEntityManagerInViewFilter`. Remove the custom OSIV filter. `SolrIndexingInterceptor` stays a Hibernate interceptor and is wired with the `hibernate.session_factory.interceptor` JPA property.
- Spring Batch 6: use the new `org.springframework.batch.core.job.*`, `core.step.*` and `core.launch` packages. `JobParameters` is a record; use `JobParameter` values, `JobParametersBuilder.addJobParameter`, `JobExecution` and `StepExecution` constructors, and `InvalidJobParametersException`. Readers and writers use the required constructors.
- Spring Batch 6 registry: `JobRegistry` no longer extends `JobLocator`, so `JobLauncherImpl` and tests use `JobRegistry.getJob`.
- Batch 6 metadata schema: use `setDatabaseType("MariaDB")` and the Spring Batch 6 MariaDB sequence layout. `BATCH_JOB_INSTANCE_SEQ`, `BATCH_JOB_EXECUTION_SEQ` and `BATCH_STEP_EXECUTION_SEQ` are MariaDB sequences in the base Liquibase schema. Remove the sequence tables and their seed rows.
- Entity sequences: remove the legacy `hibernate.id.db_structure_naming_strategy=legacy` property. Each entity has an explicit `@SequenceGenerator` with `allocationSize = 1000` and its own `seq_<table>` sequence. Do not create a shared `hibernate_sequence`; create the missing entity sequences in the base Liquibase schema.
- Spring MVC 7: remove `favorPathExtension`. Register `JacksonJsonHttpMessageConverter` with the custom `objectMapper` bean in `HarvestWebMvcConfiguration.configureMessageConverters`, because the default converter no longer gets the application context's custom mapper. `CustomObjectMapperFactory` receives its services through `@Autowired` setters.
- Spring Boot 4 auto-configuration: update exclusions to the new module packages. `HarvestApplication` also excludes `BatchJdbcAutoConfiguration` and `DataSourceInitializationAutoConfiguration` because harvest configures Batch, Liquibase and its data source by hand. `PortalApplication` excludes only auto-configuration modules on the portal classpath.
- Boot 4 error pages use `org.springframework.boot.web.error.ErrorPage` and `ErrorPageRegistrar`. Replace removed `MediaType.APPLICATION_JSON_UTF8` constants with `MediaType.APPLICATION_JSON`.
- Package harvest and portal as executable Spring Boot JARs on `eclipse-temurin:17-jre`. Harvest keeps the `/harvester` context path, and portal templates and message bundles load from the classpath.

## Version map

Versions come from the Spring Boot BOMs and project POMs.
Current date: 21 December 2026.

| Part | Before upgrade | Boot 3 target | Boot 4 target (current) |
|---|---|---|---|
| Java | 11 | 17 | 17 or later |
| Spring Boot | 2.7.18 | 3.5.16 | 4.2.1 |
| Spring Framework | 5.3.31 | 6.2.19 | 7.1.1 |
| Spring Security | 5.7.11 | 6.5.11 | 7.2.1 |
| Spring Batch | 4.3.10 | 5.2.6 | 6.1.1 |
| Hibernate ORM | 5.6.15 | 6.6.53 | 7.4.18 |
| Hibernate Validator | 6.2.5 | 8.0.3 | 9.1.6 |
| Tomcat | 9.0.83 | 10.1.55 | 11.0.30 |
| Jakarta Servlet | 4.0 | 6.0 | 6.1 |
| Liquibase | 4.9.1 | 4.31.1 | 5.0.5 |
| Jackson | 2.13.5 | 2.21.4 | 3.1.9 |
| SolrJ | 8.11.2 (managed) | explicit pin needed | explicit pin needed |
| Handlebars.java | 4.1.2 | 4.6.1 | 4.6.1 |
| JTE | none | 3.2.5 | 3.2.5 |
| GeoTools | 17.1 | 35.3 | 35.3 |
| JTS | 1.13 (`com.vividsolutions`) | 1.20.0 (`org.locationtech`) | 1.20.0 |
| MariaDB JDBC | 3.1.4 | 3.5.8 | 3.5.11 |
| Lombok | 1.18.30 | 1.18.46 | 1.18.48 |

Java 17 is the conservative choice for the first step.
It is the minimum for Boot 3 and Boot 4.
Java 21 and 25 are also LTS releases and work with Boot 3.5.
Test the old geospatial and Solr client libraries before choosing them.

## Module map

| Module | Role and main technology | Runs as | Upgrade impact |
|---|---|---|---|
| `powo-core` | Shared library. Domain model, data access and services: JPA entities, validation, Jackson, Joda-Time, Solr documents, JTS and GeoTools, Spring Data JPA repositories, SolrJ queries, Liquibase changelogs, services and permissions. | Java library | High. Jakarta names, Hibernate 6 mappings and custom types, new JTS/GeoTools packages, Hibernate Criteria removal, JPA setup, SolrJ pin, Batch 6 schema changes, `@PreAuthorize` API changes. |
| `powo-harvest` | Harvester app. Spring Boot web, security and batch. Job configuration, JPA, SolrJ, Liquibase. Home of the JTE admin pages. | Spring Boot JAR on Java 17 | High. Security 7, Batch 6, Hibernate 7, embedded Tomcat 11, new batch schema, JTE setup. |
| `powo-portal` | Public web app. Spring Boot web, server and client Handlebars, JAXB, SolrJ, Gulp/Node 14. | Spring Boot JAR on Java 17 | High. Handlebars upgrade, servlet and JAXB names, Hibernate 6 to 7, embedded Tomcat 11. |
| `powo-dashboard` | Removed. The old Vue 2 admin SPA is replaced by JTE pages in harvest. | Removed | Removed in this change. The Node 10/14 build and CI Yarn cache entry are gone. |
| `powo-static` | Nginx ingress and static files. Serves portal assets and redirects `/admin` to harvest. | Nginx container | Low for Java. Admin path now redirects to harvest; admin files are removed. |
| `powo-db` | MariaDB 10.3 image. | Container | Low for Java. JDBC driver changes; old database image is a separate risk. |
| `powo-solr` | Solr 7.5 image and core config. | Container | Medium. SolrJ is used by the Java apps. Test the client against Solr 7.5. Server upgrade is separate. |
| `powo-geoserver` | GeoServer 2.12.2 on Tomcat 8 and Java 8. | Container | Low for Java. It does not use the app libraries. It is old and end of life in its own right. |
| `powo-geodb` | MySQL 5.5 image. | Container | Low for Java. Separate lifecycle risk. |
| `powo-builder` | Python deployment script. Calls the harvest REST API. | Container job | Low for Java. Admin URL or security changes may affect the script later. |
| Root build and CI | Maven parent, plugins, Node/Yarn, GitHub Actions. | Build | Medium to high. Java 17, Boot 3 parent, old Maven plugins, Docker base images and CI JDK. |

## Upgrade impact

Severity:

- **High**: breaks the build or core behaviour. Needs a design step and real database/Solr tests.
- **Medium**: local code or build changes. Needs review and focused tests.
- **Low**: version or configuration change with little code impact.

### Platform and frameworks

| Change | Now to target | Modules | Severity | Impact and work |
|---|---|---|---|---|
| Java and compiler | 11 to 17 | All Java modules, Docker, CI | High | Required by Boot 3. Update `java.version`, CI Java version and Tomcat base images. Java 11 APIs and libraries may need checks. |
| Spring Boot | 2.7.18 to 3.5.16 | Root, harvest, portal | High | Changes the managed versions of most libraries. Boot 3.5 no longer manages some dependencies used here. See the POM table below. |
| Jakarta EE packages | `javax.*` to `jakarta.*` | Model, persistence, harvest, portal | High | Update JPA, validation, servlet and JAXB imports and coordinates. Do not replace `javax.sql` or `javax.xml.parsers`; they remain in the JDK. This is broad but mechanical. |
| Tomcat | 9 to 11.0 (embedded) | Harvest and portal JARs and Dockerfiles | High | Tomcat 9 is Servlet 4 and `javax.servlet`. Spring Boot 4 embeds Tomcat 11 (Servlet 6.1) with `jakarta.servlet`. Both apps run as executable JARs on `eclipse-temurin:17-jre`. |
| Spring Security | 5.7 to 6.5 | Harvest security config, service, model | Medium | `antMatchers` is removed. Use `requestMatchers`, the lambda DSL and the new CSRF setup. The ACL permission classes and `@PreAuthorize` checks should still work. |
| Spring Batch | 4.3 to 5.2 | Harvest jobs and tests | High | `JobBuilderFactory` and `StepBuilderFactory` must be replaced by `JobBuilder` and `StepBuilder`. Pass the `JobRepository` and transaction manager. `ItemWriter.write(List)` becomes `write(Chunk)`. `HibernateCursorItemReader` and `HibernateItemWriter` are removed in 5.2. Use JPA readers and writers. `JobExecutionListenerSupport` needs the interface form. |
| Batch metadata schema | Batch 4 tables to Batch 5 tables | Persistence changelogs | High | The current tables use the Batch 4 layout. `batch_job_execution_params` has `TYPE_CD` and `KEY_NAME`; Batch 5 uses `PARAMETER_NAME`, `PARAMETER_TYPE`, `PARAMETER_VALUE` and `IDENTIFYING`. `batch_step_execution.START_TIME` becomes `CREATE_TIME`. `batch_job_execution.job_configuration_location` is no longer used. Add a Liquibase changeset and decide whether to keep old run history. |
| Hibernate ORM | 5.6 to 6.6 | Model, persistence, service, harvest, portal | High | The Maven group moves from `org.hibernate` to `org.hibernate.orm`. Legacy Hibernate Criteria is removed. Spring's `orm.hibernate5` package tolerates Hibernate 6, but Spring recommends JPA-style setup. Review both `LocalSessionFactoryBean` setups. |
| Legacy Criteria and DAO support | Hibernate Criteria, `HibernateTemplate`, `HibernateDaoSupport` | Persistence and harvest | Medium to high | `DaoImpl`, `TaxonDaoImpl`, `ReferenceDaoImpl` and `TypeAndSpecimenDaoImpl` use the old Criteria API. Rewrite these queries with JPA Criteria or HQL. Move the few `HibernateTemplate` and `HibernateDaoSupport` classes to `Session` or JPA. These are small in number but central to data access. |
| Custom Hibernate types | `@TypeDef`, `@Type`, Jadira 6.0.1 | Model entities | High | Jadira 6.0.1 targets Hibernate 5. Hibernate 6 removes the string-based `@TypeDef` pattern. Replace `dateTimeUserType` and `durationUserType` with JPA `AttributeConverter` classes. Replace `termUserType` with an `AttributeConverter` or a class-based Hibernate type. Replace `@Type(type="text")` with a Jakarta `@Lob` or `@JdbcTypeCode`. Keep column types unchanged. |
| Hibernate Validator | 6.2 to 8.0 | Model, harvest processors | Low to medium | Update to Jakarta validation. Replace old `org.hibernate.validator.constraints.NotEmpty` and `URL` where the Jakarta constraint exists. Add the validation starter if forms need it. |
| GeoTools, JTS and Hibernate Spatial | GeoTools 17.1 to 35.3, JTS 1.13 to 1.20, Hibernate Spatial 5.6 to 6.6 | Model, persistence, portal | High | This is the largest risk cluster. Hibernate 6 uses `org.locationtech.jts`, not `com.vividsolutions.jts`. GeoTools 34 and later require Java 17. Update geometry code, CRS transforms, JSON serializers and database geometry mapping. Check `Place`, `TypeAndSpecimen`, `Location`, `GeometryHelper` and the portal taxon responses. Test with real geometry data. |
| Joda-Time | 2.10.14 | Model, harvest, portal | Low for Boot 3 | Joda-Time 2.10.14 works on Java 17. Spring 6 removed its Joda formatting support, but this project uses its own converters and serializers. Keep Joda-Time for the first step. Moving to `java.time` can wait. |
| Ehcache 2 | 2.10.9.2 | Service and portal | Low | Spring 6 removed Ehcache 2 support. No code uses the cache; the portal only sets one Hibernate cache property. Remove the dependency and property. Add Ehcache 3 only if caching is needed. |
| SolrJ and Lucene | 8.11.2, Boot-managed | Model, persistence, harvest, portal | Medium | Boot 3.5 no longer manages SolrJ, and the `solr.version` property is gone. Pin `solr-solrj` and the Lucene artifacts in the root POM. For the first step, keep the 8.11 line to match the Solr 7.5 server. Upgrade the client and server together later. |
| Liquibase and logger | 4.9.1 to 4.31.1, `liquibase-slf4j` 2.0.0 to 5.1.0 | Persistence, harvest, portal | Medium | `liquibase-slf4j` 2.0.0 targets Liquibase 3 and will not work with Liquibase 4.31. Validate all changelogs on MariaDB. Add the Batch 5 schema change. |
| Jackson | 2.13.5 to 2.21.4 | Model, portal | Low | Boot 3.5 still uses Jackson 2. Custom serializers and mixins should need little change. Jackson 3 belongs to Boot 4 and changes package names. |
| MariaDB JDBC and DBCP2 | 3.1.4 to 3.5.8, 2.9.0 to 2.13.0 | Harvest, portal, persistence tests | Low | Update with the Boot BOM. Test against the MariaDB 10.3 image. |
| Lombok | 1.18.30 to 1.18.46 | All Java modules | Low | Use the Boot-managed version. Check annotation processing on Java 17. |
| Tests | JUnit 4.13.2, EasyMock 3.0, WireMock 2.6.0, XMLUnit 1.3 | All Java modules | Low to medium | Tests use JUnit 4 and EasyMock. Boot 3 tests need a Java 17 run. Update old test-only libraries only if they fail. Integration tests need MariaDB and Solr. |

### Web and templates

| Change | Now to target | Modules | Severity | Impact and work |
|---|---|---|---|---|
| JTE | None to 3.2.5 | Harvest admin | Medium | Done. Add `jte-spring-boot-starter-4` and `jte` 3.2.5. Templates are in `src/main/jte` and `jte-maven-plugin` precompiles them in the build. Harvest excludes `WebMvcAutoConfiguration` and uses `@EnableWebMvc`, so `HarvestWebMvcConfiguration` wires the `TemplateEngine` and `JteViewResolver` by hand. Generated JTE classes are excluded from JaCoCo. |
| Portal Handlebars | 4.1.2 to 4.6.1 | Portal server templates | Medium | Handlebars.java 4.4.0 and later support Spring 6 and Jakarta. The portal uses 74 `.hbs` files on the server and also precompiles the same files with Gulp for browser code. Upgrade the Java library now. Do not combine this with a full portal template rewrite. |
| Portal client Handlebars | 4.0.6 | Portal browser build | Low for Boot 3 | The browser templates are separate from the Java library. Keep them for the Boot 3 step. A later portal move to JTE must split server and browser templates first. |
| JAXB | 2.3 to 4.0 | Portal XML responses | Low | Change `javax.xml.bind` imports to `jakarta.xml.bind`. Use the Boot-managed JAXB runtime. |
| Apache HttpClient 4 | 4.5.x, no longer Boot-managed | Harvest download client and tests | Medium | Boot 3.5 manages HttpClient 5, not HttpClient 4. Pin 4.5.14 for the first step, or replace the download client with the JDK `HttpClient`. The client and its tests use the Apache 4 API. |

### Build, packaging and infrastructure

| Change | Now to target | Modules | Severity | Impact and work |
|---|---|---|---|---|
| Maven plugins | Surefire 2.8.1, JAR 2.2, WAR 3.2.0, compiler 3.8.0, frontend 1.6, Dockerfile 1.4.2, buildnumber 1.4 | Root | Medium | Several plugins are very old for Java 17. Upgrade Surefire, JAR, WAR, compiler and frontend plugins. Test the Dockerfile plugin on Java 17 or replace it. Boot 3.5 requires Maven 3.6.3 or later. |
| CI | Java 11, Yarn cache, PhantomJS libraries | `.github/workflows/ci.yml` | Medium | Set up Java 17. Keep the Node and Yarn steps while the portal still needs them. The dashboard Yarn cache entry is removed. Review the PhantomJS library step after that. |
| Docker images | `tomcat:9-jre11-slim` | Harvest and portal | High | Move both apps to executable Spring Boot JARs on `eclipse-temurin:17-jre` with Java 17. Harvest keeps the `/harvester` context path. |
| Static ingress | Nginx 1.15 | Static | Low | No Java change. The `/admin` files and location rules change with the admin migration. |
| Vue dashboard | Vue 2, Vuetify 1, Node 10/14 | Dashboard | Removed | Replaced by JTE admin pages. The build and CI cache work are gone. |
| Python builder | Python 3 | Builder | Low | No Java change. It calls the harvest API. Check the admin path and authentication only when those change. |

## POM coordinates and managed versions that need attention

Boot 3.5 changes or drops several dependencies.
These are direct build breaks if left as they are.

| Current use | Problem on Boot 3.5 | Action |
|---|---|---|
| `org.hibernate:hibernate-core` and `org.hibernate:hibernate-spatial` | Boot 3.5 manages the new group `org.hibernate.orm`. | Move to `org.hibernate.orm` coordinates. |
| `javax.persistence`, `javax.servlet`, `javax.xml.bind` | Boot 3 uses `jakarta.*`. | Move to the Jakarta coordinates. Keep JDK packages such as `javax.sql` and `javax.xml.parsers`. |
| `solr-solrj` and Lucene via `${solr.version}` | Boot 3.5 does not manage SolrJ and has no `solr.version` property. | Pin SolrJ and Lucene together in the root POM. |
| `ch.qos.logback:logback-access` | Not managed by Boot 3.5. No code uses it. | Remove the dependency. |
| `org.apache.httpcomponents:httpclient` | Boot 3.5 manages HttpClient 5, not HttpClient 4. | Pin 4.5.14 for now or migrate to the JDK `HttpClient`. |
| `org.glassfish:jakarta.el` (test) | Not managed by Boot 3.5. | Replace it with the current Jakarta EL test dependency. |
| `net.sf.ehcache:ehcache` | Not managed by Boot 3.5 and no longer supported by Spring 6. | Remove it. |
| `com.mattbertolini:liquibase-slf4j:2.0.0` | Targets Liquibase 3. | Move to 5.1.0. |
| `org.jadira.usertype:usertype.core:6.0.1.GA` | Targets Hibernate 5. | Remove and use JPA converters or new Hibernate types. |

## Upgrade dependency chain

```text
Java 17
  |
  +-- Spring Boot 3.5.16
        |
        +-- Spring Framework 6.2
        |     +-- Jakarta EE imports and Tomcat 10.1
        |     +-- Spring Security 6.5
        |     +-- Spring Batch 5.2
        |           +-- Job builders, ItemWriter signature
        |           +-- JPA readers and writers
        |           +-- Batch 5 metadata schema
        |     +-- Hibernate 6.6
        |           +-- JPA setup and DAO queries
        |           +-- AttributeConverters for Joda and Term
        |           +-- JTS locationtech and GeoTools 35.3
        |     +-- Liquibase 4.31 and liquibase-slf4j 5.1
        |     +-- portal Handlebars 4.6.1 and JAXB 4.0
        |
        +-- explicit pins: SolrJ, HttpClient 4
        +-- build: Maven plugins, Docker, CI
        +-- JTE admin (new work, after the platform is stable)
```

JTE is not a prerequisite for Boot 3.
The platform should compile and run before the admin pages are added.

## Suggested order

1. **Add the test environment.**
   Use MariaDB, Solr 7.5 and Docker.
   Make a small test that saves and reads a geometry, runs a Hibernate DAO query and starts a Batch job.
   This gives a safe base for the risky parts.
2. **Upgrade the build platform.**
   Move to Java 17 and Boot 3.5.16.
   Fix the POM coordinates, BOM gaps and old Maven plugins first.
   Update the CI JDK.
3. **Upgrade the shared modules.**
   Move the shared model, persistence and service code to Jakarta.
   Do the Hibernate 6 mapping, converters, DAO queries, JTS/GeoTools and Batch 5 schema changes.
4. **Upgrade harvest.**
   Move to Spring Batch 5, Spring Security 6 and the new Hibernate setup.
   Test harvest, reindex and the run endpoints.
5. **Upgrade portal.**
   Move to Handlebars 4.6.1, Jakarta servlet and JAXB.
   Test the main pages and the JSON/XML API.
6. **Update deployment images.**
   Move harvest and portal to executable Spring Boot JARs on Java 17.
   Build and run both JARs in the target container.
7. **Prepare the Boot 4 decision.**
   Either schedule Boot 4.2 soon after, or buy support for Boot 3.5.
   Boot 4 adds Jackson 3, Hibernate 7, Batch 6 and Tomcat 11.
8. **Done: dashboard migration with JTE.**
   The JTE admin pages live in harvest under `/admin`, and the Vue app and static admin files are removed.

## Decisions for this step

- Java 17 and Spring Boot 4.2.1 are the upgrade target. The branch first built the Boot 3.5.16 checkpoint, then moved to Boot 4.2.1.
- Use Jackson 3 and the `tools.jackson.*` packages directly, not the Jackson 2 compatibility bridge.
- Use Spring Data JPA repositories and built-in repository methods instead of custom DAOs and session helpers.
- Use short repository method names with explicit `@Query` JPQL where a derived query name would be long. Keep the commit-flush lookup as `findByIdentifierNoFlush` so normal service lookups keep the default flush mode.
- Persistence repository tests use `@DataJpaTest`. Other integration tests use Spring test annotations and the injected `DataManagementSupport` bean instead of test base classes.
- Use the Batch 6 MariaDB sequences with `setDatabaseType("MariaDB")` and update the clean base Liquibase schema. Batch history does not need migration; the deployer starts with a clean database.
- Remove the legacy Hibernate sequence setting and give each entity an explicit sequence generator.
- Keep SolrJ 8.11.2 and Solr 7.5 together for now.
- Keep Handlebars 4.6.1 and the portal templates for now.
- `powo-model`, `powo-persistence` and `powo-service` are merged into one `powo-core` module. Package names stay the same. Tests, Liquibase changelogs, resources and the shared `test-jar` live in `powo-core`.
- The shared data source, JPA, Liquibase and Solr setup lives in `org.powo.persistence.config.PersistenceConfiguration` in `powo-core`. Harvest sets its extra Hibernate properties in its `application.properties`. Portal enables the Solr indexing interceptor with `solr.indexing.enabled=true` and uses the shared data source for Liquibase instead of a second data source.
- Tests use JUnit 5 (Jupiter 6.1.3 from the Boot BOM) instead of JUnit 4. `@RunWith(SpringJUnit4ClassRunner.class)` becomes `@ExtendWith(SpringExtension.class)`, WireMock uses `WireMockExtension`, and migrated assertions use the Jupiter order. The `org.powo.test.SolrTest` category is replaced by the `solr` JUnit tag in the root POM profiles.
- No ignored tests remain in the test suite. Obsolete ignored job tests (`DeltaNaturalLanguageDwcIntegrationTest`, `GrassbaseIntegrationTest`, `GBIFJobIntegrationTest`) are removed. `GetResourceClientTest` runs again, and the ignored integration tests now run with fixes:
  - `LocationTest.testGetEnvelopeForSolr` compares the polygon with a small numeric tolerance for the new GeoTools transform.
  - `JtsGeometryTest` drops the file generator test and the continent sample test, because the legacy sample geometry is not valid with the new JTS.
  - `OrganisationControllerIntegrationTest` expects the Hibernate Validator 9 message `must not be empty`.
  - `GetResourceClientIntegrationTest` returns 304 from WireMock only when the request has `If-Modified-Since`, and uses a local 400 response for the retry test. The retry listener now returns `true` from `open`.
  - `CalculateDerivedPropertiesJobIntegrationTest`, `DwcaCreationIntegrationTest` and `FlatFileCreatorIntegrationTest` use the synchronous test job launcher and unique job parameters. They seed real taxa: `CalculateDerivedPropertiesJobIntegrationTest` checks the derived family and order fields, and the two export tests check the exported rows and the selected facet filter. `DwcaCreationIntegrationTest` uses `ExtendedAcTerm.Multimedia` (not `GbifTerm.Image`) and overrides the output directory. `FlatFileCreatorIntegrationTest` drops the unsupported `hierarchicalChecklist` format test, sets the output directory and sort parameter, and uses the `download.query` and `download.selectedFacets` parameter names.
- Unit tests for real logic now cover `DarwinCorePropertyMap`, `SolrSearchSupport`, `TaxonServiceImpl` with the shared `ServiceImpl` behaviour, `ImageServiceImpl`, `SolrIndexingInterceptor`, `QueryBuilder` paging, harvest `DefaultJobParametersExtractor` and `CalculateDerivedPropertiesProcessor`.
- Tests found and fixed five main-code defects:
  - `TermFactory` loaded term enums before they finished static init, so any custom term enum or `DarwinCorePropertyMap` could fail first use. The known term list is now in a lazy holder class.
  - `QueryBuilder` did not map `page` to `PageNumberQuery`, so harvest readers sent an empty start and `SolrSearchSupport` hit a null unboxing error. `SolrSearchSupport` also defaults missing rows and start values.
  - `PageNumberQuery` and `PageSizeQuery` used a hard-coded default page size of 24 and did not rescale `start` when `page` was set before `page.size`. The default is now `Page.DEFAULT_PAGE_SIZE`, and `PageSizeQuery` rescales from the default when no rows are set yet.
  - `SolrIndexingInterceptor.indexObjects` now returns early for an empty collection, because Solr rejects an empty update stream.
  - `SolrItemReader` and `SolrDocumentItemReader` cleared their query builder on each page and lost the selected facet filters. They now apply the selected facets after each reset.
- JaCoCo line coverage floors are raised to `0.53` for `powo-core`, `0.26` for `powo-harvest` and `0.43` for `powo-portal`.
- The Vue 2 dashboard is removed and replaced by server-rendered JTE pages in `powo-harvest` under `/admin`:
  - Resources are the main list. The list uses the same run order as `HarvestRunService`, shows the last run and has create, edit, delete and run actions.
  - Organisations have a list and an edit page that shows the resources of each organisation.
  - Runs shows recent executions with harvest all and reindex. Config shows login, export and import.
  - Admin pages live at `/harvester/admin` and use form login with a session. `/harvester/admin/login` and `/harvester/admin/assets/**` are public, all other `/harvester/admin/**` pages require login. Admin forms use CSRF; `/harvester/api/1/**` ignores CSRF and keeps HTTP Basic auth. `GET /harvester/api/1/**` stays public. The old `/api/1/login` endpoint is removed.
  - The configuration import loop moves to `ConfigurationService`. Recent run queries move to `JobExecutionService` and are shared by the API and the admin pages.
  - The ingress redirects `/admin` to `/harvester/admin`. The `powo-static` admin files and the dashboard module are removed.
  - Review fixes after the first push: last run for a resource scans all batch history instead of the newest 200 runs; HTTP Basic auth applies only to `/api/1/**` and admin pages use form login only; login error and logout messages render; `JobExecutionInfo` converts Spring Batch 6 `LocalDateTime` times to Joda time. Integration tests cover edit, organisation detail, logout, rendered CSRF tokens, multipart import with resources and the `/harvester` context path.

- Clean-up after the upgrade:
  - `docker-compose.yml` gives the portal containers `2500M`, so the `1800m` heap fits.
  - Remove the unused Apache configs `powo-static/conf/tomcat.conf` and `powo-static/conf/httpd.conf`.
  - Harvest data paths use `powop.data.dir` with the default `/data/powop`. Set `POWOP_DATA_DIR` to change it.
  - The ingress redirects `/admin` to `/harvester/admin`, so the admin pages have one URL.
  - The docs describe harvest and portal as executable JARs, not WARs.

Still open:

- Whether the portal server templates move to JTE later.

## Verification in this change

Checked on 22 December 2026 with Java 17, MariaDB 10.11.6 and Solr 7.5.0:

- `python3 config/checkstyle/check-var.py b85e6d8e3` passes.
- Maven Checkstyle passes for `powo-core`, `powo-harvest` and `powo-portal`.
- SpotBugs passes for `powo-core`, `powo-harvest` and `powo-portal`.
- Unit tests pass: 127 core, 48 harvest and 58 portal tests, with 0 skipped.
- MariaDB integration tests pass with `-Pintegration`: 14 core persistence tests and 30 harvest tests pass, with 0 skipped. This profile excludes the `solr` tag.
- Solr integration tests pass with `-Psolr` against Solr 7.5.0: harvest runs 11 tests, all pass and 0 skipped. The profile selects the `solr` tag.
  - `SearchIntegrationTest` checks indexing, search and autocomplete (7 tests).
  - `ReIndexingJobIntegrationTest` waits for the asynchronous job and checks that it completes and indexes 2 taxa. It also runs a Batch 6 job against the updated MariaDB schema.
  - `DwcaCreationIntegrationTest` and `FlatFileCreatorIntegrationTest` seed two taxa in different families, run the download jobs, check job completion, check that the archive has 7 entries, check the exported rows and check that the selected family filter excludes the other taxon.
- Unit test line coverage: `powo-core` 55.95%, `powo-harvest` 29.14% and `powo-portal` 44.69%. The JaCoCo checks pass with floors 0.53, 0.26 and 0.43.
- CI starts the MariaDB 10.3.5 and Solr 7.5 containers for the integration test jobs.
- Functional tests and the Docker containers were not run in this VM. CI runs the MariaDB and Solr containers, builds the JARs and runs the browser acceptance tests.

## Future work

### Prefer Spring libraries over custom code

- Use a Spring-provided class when it already does the job.
  Use Spring Batch readers and writers, and Spring transaction management, instead of custom Hibernate session code.
- If an upgrade needs a custom class or workaround, record it in this section.
  Include the Spring alternative and the reason it was not used yet.
  This makes it easier to remove the custom code later without a full code review.

### Simplify the custom Jackson mapping setup

- `CustomObjectMapperFactory`, `CustomHandlerInstantiator` and the custom serializers/deserializers in `powo-core` still create the API mapper by hand.
- `HarvestWebMvcConfiguration.configureMessageConverters` registers a `JacksonJsonHttpMessageConverter` with that mapper because Spring MVC 7 no longer gives the default converter a mapper from the application context.
- `CustomObjectMapperFactory` gets its service dependencies through `@Autowired` setters on the factory bean.
- Spring alternative: use Spring Boot's Jackson auto-configuration and a normal `ObjectMapper` bean where possible, and keep only the application-specific handlers that need service lookups.
