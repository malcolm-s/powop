/*
 * This is eMonocot, a global online biodiversity information resource.
 *
 * Copyright © 2011–2015 The Board of Trustees of the Royal Botanic Gardens, Kew and The University of Oxford
 *
 * eMonocot is free software: you can redistribute it and/or modify it under the terms of the
 * GNU Affero General Public License as published by the Free Software Foundation, either version 3
 * of the License, or (at your option) any later version.
 *
 * eMonocot is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even
 * the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Affero General Public License for more details.
 *
 * The complete text of the GNU Affero General Public License is in the source repository as the file
 * ‘COPYING’.  It is also available from <http://www.gnu.org/licenses/>.
 */
package org.powo.test;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Stack;
import java.util.UUID;

import javax.sql.DataSource;

import org.powo.model.constants.TaxonomicStatus;
import org.powo.model.Annotation;
import org.powo.model.Base;
import org.powo.model.Description;
import org.powo.model.Distribution;
import org.powo.model.Image;
import org.powo.model.Place;
import org.powo.model.Reference;
import org.powo.model.Taxon;
import org.powo.model.constants.AnnotationCode;
import org.powo.model.constants.AnnotationType;
import org.powo.model.constants.DescriptionType;
import org.powo.model.constants.Location;
import org.powo.model.constants.RecordType;
import org.powo.model.registry.Organisation;
import org.powo.model.registry.Resource;
import org.powo.persistence.repository.AnnotationRepository;
import org.powo.persistence.repository.ImageRepository;
import org.powo.persistence.repository.OrganisationRepository;
import org.powo.persistence.repository.ReferenceRepository;
import org.powo.persistence.repository.ResourceRepository;
import org.powo.persistence.repository.TaxonRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.batch.core.job.JobExecution;
import org.springframework.batch.core.job.JobInstance;
import org.springframework.batch.core.job.parameters.JobParameter;
import org.springframework.batch.core.job.parameters.JobParameters;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.DatabaseMetaDataCallback;
import org.springframework.jdbc.support.JdbcUtils;
import org.springframework.jdbc.support.MetaDataAccessException;
import org.springframework.orm.jpa.JpaTransactionManager;
import org.springframework.test.jdbc.JdbcTestUtils;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.TransactionCallbackWithoutResult;
import org.springframework.transaction.support.TransactionTemplate;

/**
 *
 * @author ben
 *
 */
public class DataManagementSupport {

	private static final Logger logger = LoggerFactory.getLogger(DataManagementSupport.class);

	private static final Set<String> blacklist = Set.of("databasechangelog", "databasechangeloglock");

	@Autowired
	private JpaTransactionManager transactionManager;

	@Autowired
	private TaxonRepository taxonRepository;

	@Autowired
	private ReferenceRepository referenceRepository;

	@Autowired
	private ImageRepository imageRepository;

	@Autowired
	private AnnotationRepository annotationRepository;

	@Autowired
	private OrganisationRepository organisationRepository;

	@Autowired
	private ResourceRepository resourceRepository;

	@Autowired
	private JdbcTemplate jdbc;

	@Autowired
	private DataSource datasource;

	private String[] tableNames;
	private TransactionTemplate transaction;

	public void inTransaction(TransactionCallbackWithoutResult action) {
		if (transaction == null) {
			transaction = new TransactionTemplate(transactionManager);
		}

		transaction.execute(action);
	}

	public void save() {
		inTransaction(new TransactionCallbackWithoutResult() {
			protected void doInTransactionWithoutResult(TransactionStatus status) {
				for (var obj : setUp) {
					if (obj.getClass().equals(Taxon.class)) {
						taxonRepository.save((Taxon) obj);
					} else if (obj.getClass().equals(Image.class)) {
						imageRepository.save((Image) obj);
					} else if (obj.getClass().equals(Annotation.class)) {
						annotationRepository.save((Annotation) obj);
					} else if (obj.getClass().equals(Organisation.class)) {
						organisationRepository.save((Organisation) obj);
					} else if (obj.getClass().equals(Reference.class)) {
						referenceRepository.save((Reference) obj);
					} else if (obj.getClass().equals(Resource.class)) {
						resourceRepository.save((Resource) obj);
					} else {
						logger.error("WHAT is a " + obj.toString());
						throw new IllegalArgumentException("Unknown class. Unable to save object:" + obj);
					}
				}
				taxonRepository.flush();
			}
		});
	}

	public void clear() {
		JdbcTestUtils.deleteFromTables(jdbc, tableNames());
	}

	private String[] tableNames() {
		if (tableNames == null) {
			var tables = new ArrayList<String>();
			try {
				JdbcUtils.extractDatabaseMetaData(datasource, new DatabaseMetaDataCallback() {
					@Override
					public Object processMetaData(java.sql.DatabaseMetaData dbmd) throws SQLException, MetaDataAccessException {
						var rs = dbmd.getTables(null, null, null, new String[]{"TABLE"});
						while (rs.next()) {
							var tableName = rs.getString(3);
							if (!blacklist.contains(tableName)) {
								tables.add(tableName);
							}
						}
						return null;
					}
				});
			} catch (Exception e) {
				throw new IllegalStateException("Could not list database tables", e);
			}
			tableNames = tables.toArray(new String[tables.size()]);
		}

		return tableNames;
	}

	/**
	 * A list of objects in the order they were created.
	 */
	protected List<Object> setUp = new ArrayList<Object>();

	/**
	 * A stack of objects.
	 */
	protected Stack<Object> tearDown = new Stack<Object>();


	/**
	 * @return the setUp
	 */
	public List<Object> getSetUp() {
		return setUp;
	}

	/**
	 * @param setUp the setUp to set
	 */
	public void setSetUp(List<Object> setUp) {
		this.setUp = setUp;
	}

	/**
	 * @return the tearDown
	 */
	public Stack<Object> getTearDown() {
		return tearDown;
	}

	/**
	 * @param tearDown the tearDown to set
	 */
	public void setTearDown(Stack<Object> tearDown) {
		this.tearDown = tearDown;
	}

	/**
	 *
	 * @param identifier Set the identifier of the place
	 * @param name Set the name of the place
	 * @return a new place
	 */
	public Place createPlace(String identifier, String name) {
		Place place = new Place();
		place.setIdentifier(identifier);
		place.setTitle(name);
		setUp.add(place);
		tearDown.push(place);
		return place;
	}

	/**
	 *
	 * @param jobId set the job id
	 * @param object set the object id
	 * @param type Set the annotation type
	 * @param recordType Set the record type
	 * @param code Set the annotation code
	 * @param source TODO
	 * @return an annotation
	 */
	public Annotation createAnnotation(Long jobId,
			Base object, AnnotationType type,
			RecordType recordType, AnnotationCode code, Organisation source) {
		Annotation annotation = new Annotation();
		annotation.setAnnotatedObj(object);
		annotation.setJobId(jobId);
		annotation.setType(type);
		annotation.setRecordType(recordType);
		annotation.setCode(code);
		annotation.setAuthority(source);
		return annotation;
	}

	/**
	 *
	 * @param taxon Set the taxon
	 * @param feature Set the feature
	 * @param content Set the content
	 * @param reference Set the reference
	 * @return a text content object
	 */
	public Description createDescription(Taxon taxon,
			DescriptionType feature, String content,
			Reference reference) {
		Description description = new Description();
		description.setIdentifier(UUID.randomUUID().toString());
		description.setType(feature);
		description.setDescription(content);
		description.setTaxon(taxon);
		if (reference != null) {
			description.getReferences().add(reference);
		}
		taxon.getDescriptions().add(description);
		return description;
	}

	/**
	 *
	 * @param name
	 *            the name of the taxon
	 * @param identifier
	 *            set the identifier of the taxon
	 * @param parent
	 *            the taxonomic parent
	 * @param accepted
	 *            the accepted name
	 * @param family
	 *            the family
	 * @param source  set the source
	 * @param distributions
	 *            the distribution of the taxon
	 * @return a new taxon
	 */
	public Taxon createTaxon(String name,
			String identifier,
			Taxon parent, Taxon accepted, String family,
			Organisation source,
			Location... distributions) {
		Taxon taxon = new Taxon();
		taxon.setScientificName(name);
		taxon.setFamily(family);
		taxon.setIdentifier(identifier);
		taxon.setAuthority(source);

		Reference reference = new Reference();
		reference.setIdentifier(UUID.randomUUID().toString());
		taxon.setNamePublishedIn(reference);
		if (parent != null) {
			taxon.setParentNameUsage(parent);
			parent.getChildNameUsages().add(taxon);
		}

		if (accepted != null) {
			taxon.setAcceptedNameUsage(accepted);
			taxon.setTaxonomicStatus(TaxonomicStatus.Synonym);
			accepted.getSynonymNameUsages().add(taxon);
		}

		for (Location region : distributions) {
			Distribution distribution = new Distribution();
			distribution.setIdentifier(UUID.randomUUID().toString());
			distribution.setLocation(region);
			distribution.setTaxon(taxon);
			taxon.getDistribution().add(distribution);
		}
		setUp.add(taxon);
		tearDown.push(taxon);
		return taxon;
	}

	/**
	 * @param base
	 *            Set the annotated object
	 * @return a new annotation
	 */
	public Annotation createAnnotation(Base base) {
		Annotation annotation = new Annotation();
		annotation.setAnnotatedObj(base);
		return annotation;
	}

	/**
	 *
	 * @param caption
	 *            Set the caption
	 * @param identifier
	 *            Set the identifier
	 * @param source Set the source
	 * @param taxon Set the image
	 * @param sources TODO
	 * @return an image
	 */
	public Image createImage(String caption,
			String identifier, Organisation source, Taxon taxon, Organisation[] sources) {
		Image image = new Image();
		image.setTitle(caption);
		image.setIdentifier(identifier);
		image.setTaxon(taxon);
		image.getTaxa().add(taxon);
		image.setAuthority(source);
		setUp.add(image);
		tearDown.push(image);
		return image;
	}

	/**
	 *
	 * @param identifier Set the identifier
	 * @param title Set the title
	 * @param author Set the author
	 * @return a reference
	 */
	public Reference createReference(String identifier,
			String title, String author) {
		Reference reference = new Reference();
		reference.setIdentifier(identifier);
		reference.setTitle(title);
		reference.setCreator(author);
		setUp.add(reference);
		tearDown.push(reference);
		return reference;
	}

	/**
	 *
	 * @param jobInstance
	 *            Set the job instance
	 * @return a job execution
	 */
	public JobExecution createJobExecution(JobInstance jobInstance, Map<String, JobParameter<?>> jobParameters) {
		var jobExecution = new JobExecution(0L, jobInstance, new JobParameters(java.util.Set.copyOf(jobParameters.values())));
		setUp.add(jobExecution);
		tearDown.push(jobExecution);
		return jobExecution;
	}

	/**
	 *
	 * @param id
	 *            set the id
	 * @param jobParameters
	 *            set the job parameters
	 * @param jobName
	 *            set the job name
	 * @return a job instance
	 */
	public JobInstance createJobInstance(Long id, String jobName) {
		JobInstance jobInstance = new JobInstance(id, jobName);
		setUp.add(jobInstance);
		tearDown.push(jobInstance);
		return jobInstance;
	}

	/**
	 *
	 * @param identifier Set the identifier
	 * @param uri Set the uri
	 * @return a source object
	 */
	public Organisation createSource(String identifier, String uri, String title) {
		Organisation source = new Organisation();
		source.setIdentifier(identifier);
		source.setAbbreviation(identifier);
		source.setTitle(title);
		setUp.add(source);
		tearDown.push(source);
		return source;
	}

	public Resource createResource(Organisation org, String identifier, String url) {
		Resource resource = new Resource();
		resource.setOrganisation(org);
		resource.setUri(url);
		resource.setIdentifier(identifier);
		resource.setTitle(identifier);
		setUp.add(resource);
		tearDown.push(resource);

		return resource;
	}
}