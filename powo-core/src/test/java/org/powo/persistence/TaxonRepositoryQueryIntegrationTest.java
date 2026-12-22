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

import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.powo.model.Taxon;
import org.powo.model.constants.Location;
import org.powo.model.constants.TaxonomicStatus;
import org.powo.persistence.repository.TaxonRepository;
import org.powo.test.DataManagementSupport;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionCallbackWithoutResult;

@ExtendWith(SpringExtension.class)
@DataJpaTest(showSql = false)
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Transactional(propagation = Propagation.NOT_SUPPORTED)
public class TaxonRepositoryQueryIntegrationTest {

	@Autowired
	private TaxonRepository taxons;

	@Autowired
	private DataManagementSupport data;

	@BeforeEach
	public void setUp() {
		var rootZeta = data.createTaxon("Zeta", "root-zeta", null, null, "Aaceae", null, new Location[] {});
		rootZeta.setTaxonomicStatus(TaxonomicStatus.Accepted);
		var rootAlpha = data.createTaxon("Alpha", "root-alpha", null, null, "Aaceae", null, new Location[] {});
		rootAlpha.setTaxonomicStatus(TaxonomicStatus.Accepted);
		var rootNoName = data.createTaxon(null, "root-no-name", null, null, "Aaceae", null, new Location[] {});
		rootNoName.setTaxonomicStatus(TaxonomicStatus.Accepted);
		data.createTaxon("Synonym root", "root-synonym", null, rootAlpha, "Aaceae", null, new Location[] {});
		var rootPartial = data.createTaxon("Partial root", "root-partial", null, null, "Aaceae", null,
				new Location[] {});
		rootPartial.setTaxonomicStatus(TaxonomicStatus.PartiallyAccepted);

		var childAusB = data.createTaxon("Aus b", "child-b", rootZeta, null, "Aaceae", null, new Location[] {});
		childAusB.setTaxonomicStatus(TaxonomicStatus.Accepted);
		var childAusA = data.createTaxon("Aus a", "child-a", rootZeta, null, "Aaceae", null, new Location[] {});
		childAusA.setTaxonomicStatus(TaxonomicStatus.Synonym);
		data.createTaxon("Other child", "child-other", rootAlpha, null, "Aaceae", null, new Location[] {});
		data.save();
	}

	@AfterEach
	public void tearDown() {
		data.clear();
	}

	@Test
	public void findChildrenReturnsChildrenOrderedByName() {
		var results = taxons.findChildren("root-zeta", Pageable.unpaged());
		assertEquals(List.of("Aus a", "Aus b"), names(results));
	}

	@Test
	public void findChildrenAppliesPaging() {
		var first = taxons.findChildren("root-zeta", PageRequest.of(0, 1));
		var second = taxons.findChildren("root-zeta", PageRequest.of(1, 1));
		assertEquals(List.of("Aus a"), names(first));
		assertEquals(List.of("Aus b"), names(second));
	}

	@Test
	public void findAcceptedRootsReturnsAcceptedRootsOrderedByName() {
		var results = taxons.findAcceptedRoots(TaxonomicStatus.Accepted, Pageable.unpaged());
		assertEquals(List.of("Alpha", "Zeta"), names(results));
	}

	@Test
	public void findAcceptedRootsAppliesPaging() {
		var results = taxons.findAcceptedRoots(TaxonomicStatus.Accepted, PageRequest.of(0, 1));
		assertEquals(List.of("Alpha"), names(results));
	}

	@Test
	public void findByIdentifierNoFlushReturnsPersistedTaxon() {
		var result = taxons.findByIdentifierNoFlush("child-a");
		assertTrue(result.isPresent());
		assertEquals("Aus a", result.get().getScientificName());
	}

	@Test
	public void findByIdentifierNoFlushDoesNotFlushPendingTaxon() {
		data.inTransaction(new TransactionCallbackWithoutResult() {
			@Override
			protected void doInTransactionWithoutResult(TransactionStatus status) {
				var taxon = data.createTaxon("Pending", "pending-taxon", null, null, "Aaceae", null,
						new Location[] {});
				taxon.setTaxonomicStatus(TaxonomicStatus.Accepted);
				taxons.save(taxon);
				assertTrue(taxons.findByIdentifierNoFlush("pending-taxon").isEmpty());
				assertTrue(taxons.findByIdentifier("pending-taxon").isPresent());
			}
		});
	}

	private static List<String> names(List<Taxon> results) {
		return results.stream().map(Taxon::getScientificName).toList();
	}
}
