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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.powo.persistence.repository.ReferenceRepository;
import org.powo.test.DataManagementSupport;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionCallbackWithoutResult;

@ExtendWith(SpringExtension.class)
@DataJpaTest(showSql = false)
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Transactional(propagation = Propagation.NOT_SUPPORTED)
public class ReferenceRepositoryQueryIntegrationTest {

	@Autowired
	private ReferenceRepository references;

	@Autowired
	private DataManagementSupport data;

	@Autowired
	private JdbcTemplate jdbc;

	@BeforeEach
	public void setUp() {
		data.createReference("ref-one", "First title", "First author");
		data.save();
	}

	@AfterEach
	public void tearDown() {
		data.clear();
	}

	@Test
	public void findByIdentifierNoFlushReturnsPersistedReference() {
		var result = references.findByIdentifierNoFlush("ref-one");
		assertTrue(result.isPresent());
		assertEquals("First title", result.get().getTitle());
	}

	@Test
	public void linkTaxonIgnoresDuplicatePairs() {
		data.createTaxon("Aus", "urn:lsid:example.com:taxon:1", null, null, null, null);
		data.save();
		data.inTransaction(new TransactionCallbackWithoutResult() {
			@Override
			protected void doInTransactionWithoutResult(TransactionStatus status) {
				references.linkTaxon("ref-one", "urn:lsid:example.com:taxon:1");
				references.linkTaxon("ref-one", "urn:lsid:example.com:taxon:1");
			}
		});
		assertEquals(1, jdbc.queryForObject("select count(*) from taxon_reference", Integer.class));
	}

	@Test
	public void findByIdentifierNoFlushDoesNotFlushPendingReference() {
		data.inTransaction(new TransactionCallbackWithoutResult() {
			@Override
			protected void doInTransactionWithoutResult(TransactionStatus status) {
				var reference = data.createReference("ref-pending", "Pending title", "Pending author");
				references.save(reference);
				assertTrue(references.findByIdentifierNoFlush("ref-pending").isEmpty());
				assertTrue(references.findByIdentifier("ref-pending").isPresent());
			}
		});
	}
}
