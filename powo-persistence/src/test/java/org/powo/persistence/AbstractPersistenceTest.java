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
package org.powo.persistence;

import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Set;

import javax.sql.DataSource;

import org.junit.runner.RunWith;
import org.powo.model.Annotation;
import org.powo.model.Image;
import org.powo.model.Reference;
import org.powo.model.Taxon;
import org.powo.model.registry.Organisation;
import org.powo.model.registry.Resource;
import org.powo.persistence.repository.AnnotationRepository;
import org.powo.persistence.repository.ImageRepository;
import org.powo.persistence.repository.OrganisationRepository;
import org.powo.persistence.repository.ReferenceRepository;
import org.powo.persistence.repository.ResourceRepository;
import org.powo.persistence.repository.TaxonRepository;
import org.powo.test.DataManagementSupport;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.DatabaseMetaDataCallback;
import org.springframework.jdbc.support.JdbcUtils;
import org.springframework.jdbc.support.MetaDataAccessException;
import org.springframework.orm.jpa.JpaTransactionManager;
import org.springframework.test.context.junit4.SpringJUnit4ClassRunner;
import org.springframework.test.jdbc.JdbcTestUtils;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.TransactionCallbackWithoutResult;
import org.springframework.transaction.support.TransactionTemplate;

import com.google.common.collect.ImmutableSet;

@RunWith(SpringJUnit4ClassRunner.class)
public abstract class AbstractPersistenceTest extends DataManagementSupport {

	private static Logger logger = LoggerFactory.getLogger(AbstractPersistenceTest.class);

	@Autowired
	private JpaTransactionManager transactionManager;

	@Autowired
	protected TaxonRepository taxonRepository;

	@Autowired
	protected ReferenceRepository referenceRepository;

	@Autowired
	protected ImageRepository imageRepository;

	@Autowired
	protected AnnotationRepository annotationRepository;

	@Autowired
	protected OrganisationRepository organisationRepository;

	@Autowired
	protected ResourceRepository resourceRepository;

	@Autowired
	private JdbcTemplate jdbc;

	@Autowired
	private DataSource datasource;

	private String[] tableNames;
	private TransactionTemplate transaction;

	protected void inTransaction(TransactionCallbackWithoutResult action) {
		if(transaction == null) {
			transaction = new TransactionTemplate(transactionManager);
		}

		transaction.execute(action);
	}

	public final void doSetUp() throws Exception {
		setUpTestData();
		inTransaction(new TransactionCallbackWithoutResult() {
			protected void doInTransactionWithoutResult(TransactionStatus status) {
				for (Object obj : getSetUp()) {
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
			}
		});
	}

	public final void doTearDown() {
		JdbcTestUtils.deleteFromTables(jdbc, tableNames());
	}

	public final TaxonRepository getTaxonRepository() {
		return taxonRepository;
	}

	public final ImageRepository getImageRepository() {
		return imageRepository;
	}

	public final AnnotationRepository getAnnotationRepository() {
		return annotationRepository;
	}

	private static final Set<String> blacklist = ImmutableSet.<String>of("databasechangelog", "databasechangeloglock");
	private String[] tableNames()  {
		if(tableNames == null) {
			final ArrayList<String> tables = new ArrayList<>();
			try {
				JdbcUtils.extractDatabaseMetaData(datasource, new DatabaseMetaDataCallback() {
					@Override
					public Object processMetaData(DatabaseMetaData dbmd) throws SQLException, MetaDataAccessException {
						ResultSet rs = dbmd.getTables(null, null, null, new String[]{"TABLE"});
						while (rs.next()) {
							String tableName = rs.getString(3);
							if(!blacklist.contains(tableName)) {
								tables.add(tableName);
							}
						}
						return null;
					}
				});
			} catch (Exception e) {
				e.printStackTrace();
			}
			tableNames = tables.toArray(new String[tables.size()]);
		}

		return tableNames;
	}
}
