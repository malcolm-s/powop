# Upgrade map: Java, Spring Boot and templates

## Summary

Status on 21 December 2026: the platform is upgraded to Spring Boot 4.2.1.
The platform now uses Java 17, Spring Boot 4.2.1, Tomcat 11.0, Jakarta EE 6.1, Hibernate 7.4, Spring Security 7.2, Spring Batch 6.1, Liquibase 5.0, Jackson 3.1 and Handlebars 4.6.1 with GeoTools 35.3 and JTS 1.20.
SolrJ stays at 8.11.2 and the portal stays on Handlebars.
The database starts clean, so the Batch 6 schema is written into the base Liquibase schema.

The branch first implemented the Java 17 and Spring Boot 3.5.16 checkpoint, then continued to Spring Boot 4.2.1.
Spring Boot 4 still requires Java 17.
It adds Spring Framework 7, Hibernate 7, Spring Batch 6, Spring Security 7, Tomcat 11, Liquibase 5 and Jackson 3.
Spring Boot 3.5.16 was the last free release of the 3.5 line, and its free support ended on 30 June 2026.
The team chose the direct Boot 4 move to get a supported runtime.
This note keeps the comparison with the Boot 2 to Boot 3 steps and adds the Boot 4 decisions below.
JTE is still a small addition after the platform upgrade.

## Spring Boot 4.2.1 changes

- Jackson 3: move code to `tools.jackson.*`, build mappers with `JsonMapper.builder()`, and use `ValueSerializer`, `ValueDeserializer`, `KeyDeserializer`, `SerializationContext` and `DatabindException`.
- Jackson 3 removed features: use `Separators` for the configuration export pretty printer, `writeStringProperty` in `TaxonSerializer`, and `VisibilityChecker` instead of `MapperFeature.AUTO_DETECT_*` in `Bibliography`.
- Hibernate 7: replace `@Where` with `@SQLRestriction`. Replace the removed Hibernate `SAVE_UPDATE` and `DELETE` cascades with `PERSIST`, `MERGE` and `REMOVE`. `DaoImpl.saveOrUpdate` persists a new object (`id == null`) and merges a detached object to keep the old save-or-update behaviour.
- Hibernate 7 DAO methods: use the JPA `Session` methods `persist`, `merge`, `remove`, `getReference` and `find`. `SolrIndexingInterceptor` implements `org.hibernate.Interceptor` directly.
- Spring Framework 7 removed `org.springframework.orm.hibernate5`. Use `org.springframework.orm.jpa.hibernate.LocalSessionFactoryBean` and `HibernateTransactionManager`. The new `org.powo.persistence.hibernate.OpenSessionInViewFilter` subclasses Spring's `OpenEntityManagerInViewFilter` to keep Open-Session-In-View and `FlushMode.MANUAL` for the Hibernate session factory.
- Spring Batch 6: use the new `org.springframework.batch.core.job.*`, `core.step.*` and `core.launch` packages. `JobParameters` is a record; use `JobParameter` values, `JobParametersBuilder.addJobParameter`, `JobExecution` and `StepExecution` constructors, and `InvalidJobParametersException`. Readers and writers use the required constructors.
- Spring Batch 6 registry: `JobRegistry` no longer extends `JobLocator`, so `JobLauncherImpl` and tests use `JobRegistry.getJob`.
- Batch 6 metadata schema: keep `setDatabaseType("MySQL")` and update the base Liquibase schema to the Batch 6 MySQL layout. Rename `batch_job_seq` to `batch_job_instance_seq` and add the `UNIQUE_KEY` column and initial row to the three sequence tables. Update test table blacklists.
- Spring MVC 7: remove `favorPathExtension`. Register `JacksonJsonHttpMessageConverter` with the custom `objectMapper` bean in `HarvestWebMvcConfiguration.configureMessageConverters`, because the default converter no longer gets the application context's custom mapper. `CustomObjectMapperFactory` receives its services through `@Autowired` setters.
- Spring Boot 4 auto-configuration: update exclusions to the new module packages. `HarvestApplication` also excludes `BatchJdbcAutoConfiguration` and `DataSourceInitializationAutoConfiguration` because harvest configures Batch, Liquibase and its data source by hand. `PortalApplication` excludes only auto-configuration modules on the portal classpath.
- Boot 4 error pages use `org.springframework.boot.web.error.ErrorPage` and `ErrorPageRegistrar`. Replace removed `MediaType.APPLICATION_JSON_UTF8` constants with `MediaType.APPLICATION_JSON`.
- Update harvest and portal Docker base images to `tomcat:11.0-jdk17-temurin`.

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
| `powo-model` | Shared domain model. JPA entities, validation, Jackson, Joda-Time, Solr documents, JTS and GeoTools. | Java library | High. Jakarta names, Hibernate 6 mappings and custom types, new JTS/GeoTools packages. |
| `powo-persistence` | Shared data access. Spring ORM, Hibernate DAOs, SolrJ queries, Liquibase changelogs. | Java library | High. Hibernate Criteria removal, Hibernate 6 setup, SolrJ pin, Batch 5 schema changes. |
| `powo-service` | Shared services and permissions. Spring context and `@PreAuthorize`. Ehcache 2 dependency is unused. | Java library | Low to medium. Small API changes; remove unused Ehcache 2. |
| `powo-harvest` | Harvester app. Spring Boot web, security and batch. Job configuration, Hibernate, SolrJ, Liquibase. Target home for JTE admin. | WAR on Tomcat | High. Security 6, Batch 5, Hibernate 6, Tomcat 10, new batch schema, JTE setup. |
| `powo-portal` | Public web app. Spring Boot web, server and client Handlebars, JAXB, SolrJ, Gulp/Node 14. | WAR on Tomcat | High. Handlebars upgrade, servlet and JAXB names, Hibernate 6, Tomcat 10. |
| `powo-dashboard` | Old admin SPA. Vue 2, Vuetify 1, Vuex, Axios. Node 10/14 build. | Static files | No Java impact. Remove it when JTE admin replaces it. |
| `powo-static` | Nginx ingress and static files. Serves portal assets and `/admin`. | Nginx container | Low for Java. Admin path and dashboard file wiring change with the admin migration. |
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
| Tomcat | 9 to 10.1 | Harvest and portal WARs and Dockerfiles | High | Tomcat 9 is Servlet 4 and `javax.servlet`. Tomcat 10.1 is Servlet 6 and `jakarta.servlet`. Both Dockerfiles use `tomcat:9-jre11-slim`. The deployed Tomcat must be 10.1. |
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
| JTE | None to 3.2.5 | Harvest admin | Medium | Add `jte-spring-boot-starter-3` and `jte`. Put templates in `src/main/jte`. Precompile templates in the build. Harvest currently excludes `WebMvcAutoConfiguration` and uses `@EnableWebMvc`; change that or wire the JTE view resolver by hand. JTE is new code, so it does not need to block the platform upgrade. |
| Portal Handlebars | 4.1.2 to 4.6.1 | Portal server templates | Medium | Handlebars.java 4.4.0 and later support Spring 6 and Jakarta. The portal uses 74 `.hbs` files on the server and also precompiles the same files with Gulp for browser code. Upgrade the Java library now. Do not combine this with a full portal template rewrite. |
| Portal client Handlebars | 4.0.6 | Portal browser build | Low for Boot 3 | The browser templates are separate from the Java library. Keep them for the Boot 3 step. A later portal move to JTE must split server and browser templates first. |
| JAXB | 2.3 to 4.0 | Portal XML responses | Low | Change `javax.xml.bind` imports to `jakarta.xml.bind`. Use the Boot-managed JAXB runtime. |
| Apache HttpClient 4 | 4.5.x, no longer Boot-managed | Harvest download client and tests | Medium | Boot 3.5 manages HttpClient 5, not HttpClient 4. Pin 4.5.14 for the first step, or replace the download client with the JDK `HttpClient`. The client and its tests use the Apache 4 API. |

### Build, packaging and infrastructure

| Change | Now to target | Modules | Severity | Impact and work |
|---|---|---|---|---|
| Maven plugins | Surefire 2.8.1, JAR 2.2, WAR 3.2.0, compiler 3.8.0, frontend 1.6, Dockerfile 1.4.2, buildnumber 1.4 | Root | Medium | Several plugins are very old for Java 17. Upgrade Surefire, JAR, WAR, compiler and frontend plugins. Test the Dockerfile plugin on Java 17 or replace it. Boot 3.5 requires Maven 3.6.3 or later. |
| CI | Java 11, Yarn cache, PhantomJS libraries | `.github/workflows/ci.yml` | Medium | Set up Java 17. Keep the Node and Yarn steps while the portal still needs them. Remove the dashboard Yarn cache entry when the Vue app is removed. Review the PhantomJS library step after that. |
| Docker images | `tomcat:9-jre11-slim` | Harvest and portal | High | Move both WAR images to Tomcat 10.1 and Java 17. Keep the existing context paths. |
| Static ingress | Nginx 1.15 | Static | Low | No Java change. The `/admin` files and location rules change with the admin migration. |
| Vue dashboard | Vue 2, Vuetify 1, Node 10/14 | Dashboard | Low for Boot 3 | No Java dependency. Remove it when JTE admin is ready. This also removes its build and CI cache work. |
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
   Move `powo-model`, `powo-persistence` and `powo-service` to Jakarta.
   Do the Hibernate 6 mapping, converters, DAO queries, JTS/GeoTools and Batch 5 schema changes.
4. **Upgrade harvest.**
   Move to Spring Batch 5, Spring Security 6 and the new Hibernate setup.
   Test harvest, reindex and the run endpoints.
5. **Upgrade portal.**
   Move to Handlebars 4.6.1, Jakarta servlet and JAXB.
   Test the main pages and the JSON/XML API.
6. **Update deployment images.**
   Move harvest and portal to Tomcat 10.1 on Java 17.
   Build and run both WARs in the target container.
7. **Prepare the Boot 4 decision.**
   Either schedule Boot 4.2 soon after, or buy support for Boot 3.5.
   Boot 4 adds Jackson 3, Hibernate 7, Batch 6 and Tomcat 11.
8. **Resume the dashboard migration with JTE.**
   Add the JTE starter and the admin pages, then remove the Vue app and static admin files.
   This step still needs the earlier decisions on the admin URL and page login.

## Decisions for this step

- Java 17 and Spring Boot 4.2.1 are the upgrade target. The branch first built the Boot 3.5.16 checkpoint, then moved to Boot 4.2.1.
- Use Jackson 3 and the `tools.jackson.*` packages directly, not the Jackson 2 compatibility bridge.
- Use the Batch 6 MySQL sequence tables with `setDatabaseType("MySQL")` and update the clean base Liquibase schema. Batch history does not need migration; the deployer starts with a clean database.
- Keep SolrJ 8.11.2 and Solr 7.5 together for now.
- Keep Handlebars 4.6.1 and the portal templates for now.
- The harvest keeps `HibernateTransactionManager` for now. The custom Hibernate session writer uses the same transactional session as the DAOs; JPA readers open their own entity manager. This is a temporary bridge; see [Future work](#future-work).

Still open:

- When to replace the custom Hibernate session code and `OpenSessionInViewFilter` with JPA and Spring Data.
- The admin URL and login rules for the JTE work.
- Whether the portal server templates move to JTE later.

## Verification in this change

Checked on 21 December 2026 with Java 17, MariaDB 10.11.6 and Solr 7.5.0:

- `python3 config/checkstyle/check-var.py 7bdcdbe89` passes.
- Maven Checkstyle passes for `powo-model`, `powo-persistence`, `powo-service`, `powo-harvest` and `powo-portal`.
- SpotBugs passes for `powo-model`, `powo-persistence`, `powo-service`, `powo-harvest` and `powo-portal`.
- Unit tests pass: 84 model, 8 persistence, 24 harvest (3 skipped) and 58 portal tests.
- MariaDB integration tests pass with `-Pintegration`: 3 persistence tests pass. Harvest runs 19 tests: 12 pass, 7 are skipped by `@Ignore` and 0 fail. This profile excludes the `org.powo.test.SolrTest` category.
- Solr integration tests pass with `-Psolr` against Solr 7.5.0: 7 persistence tests pass. Harvest runs 6 tests: 1 passes and 5 are skipped by `@Ignore`.
  - `ReIndexingJobIntegrationTest` waits for the asynchronous job and checks that it completes and indexes 2 taxa. It also runs a Batch 6 job against the updated MariaDB schema.
- CI starts the MariaDB 10.3.5 and Solr 7.5 containers for the integration test jobs.
- Functional tests, the Docker containers and Tomcat deployment were not run in this VM. CI runs the MariaDB and Solr containers and builds the WARs.

## Future work

### Prefer Spring libraries over custom code

- Use a Spring-provided class when it already does the job.
  Use Spring Batch readers and writers, and Spring transaction management, instead of custom Hibernate session code.
- If an upgrade needs a custom class or workaround, record it in this section.
  Include the Spring alternative and the reason it was not used yet.
  This makes it easier to remove the custom code later without a full code review.

### Review the ignored Solr integration tests

- `FlatFileCreatorIntegrationTest`, `GBIFJobIntegrationTest` and both `DwcaCreationIntegrationTest` tests stay `@Ignore`.
- They were ignored before the upgrade. The Solr CI job runs them when the `@Ignore` marks are removed.

### Replace the custom Open-Session-In-View filter

- Spring Framework 7 removed `org.springframework.orm.hibernate5.OpenSessionInViewFilter`.
- `org.powo.persistence.hibernate.OpenSessionInViewFilter` is a small subclass of Spring's `OpenEntityManagerInViewFilter` that finds the Hibernate `sessionFactory` bean and keeps `FlushMode.MANUAL`. Harvest and portal use it so lazy loading works outside transactions, as before.
- Spring alternative: move to `JpaTransactionManager` and a JPA `EntityManagerFactory`, then use Spring's `OpenEntityManagerInViewFilter` directly. Do this with the JPA/Spring Data migration below.

### Replace the saveOrUpdate cascade emulation

- Hibernate 7 removed `Session.saveOrUpdate` and the `SAVE_UPDATE`/`DELETE` cascade types.
- `DaoImpl.saveOrUpdate` persists an object with a null id and merges a detached object. Entity associations use `PERSIST`, `MERGE` and `REMOVE` cascades to keep the old behaviour.
- Spring alternative: make new and detached saves explicit in services and repositories, then use JPA `persist`/`merge` with Spring Data repositories. Remove this helper when the DAO layer moves to Spring Data.

### Simplify the custom Jackson mapping setup

- `CustomObjectMapperFactory`, `CustomHandlerInstantiator` and the custom serializers/deserializers in `powo-model` still create the API mapper by hand.
- `HarvestWebMvcConfiguration.configureMessageConverters` registers a `JacksonJsonHttpMessageConverter` with that mapper because Spring MVC 7 no longer gives the default converter a mapper from the application context.
- `CustomObjectMapperFactory` gets its service dependencies through `@Autowired` setters on the factory bean.
- Spring alternative: use Spring Boot's Jackson auto-configuration and a normal `ObjectMapper` bean where possible, and keep only the application-specific handlers that need service lookups.

### Replace the custom Hibernate session writer with Spring Batch JPA support

- Replace `HibernateSessionItemWriter` with Spring Batch `JpaItemWriter`.
- Replace the harvest `HibernateTransactionManager` with `JpaTransactionManager`, and provide a transactional `EntityManager` to the JPA writer.
- Keep the current chunk behavior: save or update entities, flush after each chunk, and clear the session after each chunk.
- `HibernateDeletingWriter`, `SingleRecordQueryTasklet` and `TaxonDeletingWriter` also use a Hibernate `Session` directly, because Spring 7 removed `org.springframework.orm.hibernate5` and Hibernate 7 removed the old `Session` helpers. Move them to JPA or Spring Data in the same change.
- This change is not needed for the Boot 4 upgrade.
  It needs a separate change and real database job tests, because the current transaction manager binds a Hibernate `Session`, not a transactional `EntityManager`.

### Replace the custom SearchableObject lookup with Spring Data

- `SearchableObject` is a `@MappedSuperclass`, so Hibernate 7 cannot query it directly.
- `SearchableObjectDaoImpl.find(String, String)` walks the JPA metamodel, searches each concrete `SearchableObject` entity and checks that the result is unique.
- This is a custom workaround. Move to Spring Data repositories or a different mapping when the data layer moves to Spring Data.

### Align the Batch metadata schema with Spring Batch 6

- `HarvestBatchConfiguration` sets `setDatabaseType("MySQL")` and uses the Batch 6 MySQL sequence tables: `BATCH_JOB_INSTANCE_SEQ`, `BATCH_JOB_EXECUTION_SEQ` and `BATCH_STEP_EXECUTION_SEQ` with `ID` and `UNIQUE_KEY`.
- The clean base Liquibase schema and seed data now match this layout.
- This works on MariaDB with `MySQLMaxValueIncrementer`, but it differs from the Spring Batch 6 MariaDB schema, which uses database sequences instead of tables.
- Before changing the batch database type to `MariaDB`, add a Liquibase changeset for existing databases and switch to the MariaDB sequence layout.

### Remove the legacy Hibernate sequence naming setting

- `hibernate.id.db_structure_naming_strategy=legacy` is set in the persistence, harvest and portal session factories to keep the existing `hibernate_sequence`.
- Remove it when a database migration renames the Hibernate sequence to the Hibernate 6 default.
