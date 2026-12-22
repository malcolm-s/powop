package org.powo.model;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Arrays;
import java.util.List;

import com.google.common.collect.Sets;

import org.powo.model.constants.TaxonomicStatus;
import org.powo.model.registry.Organisation;
import org.junit.jupiter.api.Test;

public class TaxonTest {

	TaxonomicStatus[] synonyms = new TaxonomicStatus[] {
			TaxonomicStatus.Synonym,
			TaxonomicStatus.Heterotypic_Synonym,
			TaxonomicStatus.Homotypic_Synonym,
			TaxonomicStatus.IntermediateRankSynonym,
			TaxonomicStatus.Proparte_Synonym,
			TaxonomicStatus.DeterminationSynonym};

	TaxonomicStatus[] appearsAccepted = new TaxonomicStatus[] {
			TaxonomicStatus.Accepted,
			TaxonomicStatus.Doubtful,
			TaxonomicStatus.Artificial_Hybrid,
			TaxonomicStatus.Unplaced,
			TaxonomicStatus.PartiallyAccepted,
		};

	@Test
	public void testIsTaxonSynonym() {
		Taxon taxon = new Taxon();
		assertFalse(taxon.isSynonym(), "Taxon with blank taxonomic status should not be a synonym");
		List<TaxonomicStatus> synonymList = Arrays.asList(synonyms);
		for (TaxonomicStatus status : TaxonomicStatus.values()) {
			taxon.setTaxonomicStatus(status);
			if (synonymList.contains(status)) {
				assertTrue(taxon.isSynonym(), "Taxon with " + status.toString() + " status should be a synonym");
			} else {
				assertFalse(taxon.isSynonym(), "Taxon with " + status.toString() + " status should not be a synonym");
			}
		}
	}

	@Test
	public void testIsTaxonAccepted() {
		Taxon taxon = new Taxon();
		assertFalse(taxon.isAccepted(), "Taxon with blank taxonomic status should not be accepted");
		for (TaxonomicStatus status : TaxonomicStatus.values()) {
			taxon.setTaxonomicStatus(status);
			if (status == TaxonomicStatus.Accepted || status == TaxonomicStatus.PartiallyAccepted) {
				assertTrue(taxon.isAccepted(), "Taxon with " + status.toString() + " status should be accepted");
			} else {
				assertFalse(taxon.isAccepted(), "Taxon with " + status.toString() + " status should not be accepted");
			}
		}
	}

	@Test
	public void testDoesTaxonLookAccepted() {
		Taxon taxon = new Taxon();
		assertTrue(taxon.looksAccepted(), "Taxon with blank taxonomic status should look accepted");
		List<TaxonomicStatus> acceptedList = Arrays.asList(appearsAccepted);
		for (TaxonomicStatus status : TaxonomicStatus.values()) {
			taxon.setTaxonomicStatus(status);
			if (acceptedList.contains(status)) {
				assertTrue(taxon.looksAccepted(), "Taxon with " + status.toString() + " status should appear accepted");
			} else {
				assertFalse(taxon.looksAccepted(), "Taxon with " + status.toString() + " status should not appear accepted");
			}
		}
	}

	@Test
	public void testAddAuthorityToTaxonAndRelatedTaxa() {
		var authority = new Organisation();

		var taxon = new Taxon();
		taxon.addAuthorityToTaxonAndRelatedTaxa(authority);

		assertEquals(Sets.newHashSet(authority), taxon.getAuthorities());
	}

	@Test
	public void testAddAuthorityToTaxonAndRelatedTaxaAccepted() {
		var authority = new Organisation();

		var parent = new Taxon();
		var synonym = new Taxon();

		var accepted = new Taxon();
		accepted.setTaxonomicStatus(TaxonomicStatus.Accepted);
		accepted.setSynonymNameUsages(Sets.newHashSet(synonym));
		synonym.setAcceptedNameUsage(accepted);
		accepted.setParentNameUsage(parent);
		accepted.addAuthorityToTaxonAndRelatedTaxa(authority);

		assertEquals(Sets.newHashSet(authority), accepted.getAuthorities());
		assertEquals(Sets.newHashSet(authority), accepted.getAcceptedNameAuthorities());
		assertEquals(Sets.newHashSet(), synonym.getAuthorities());
		assertEquals(Sets.newHashSet(authority), synonym.getAcceptedNameAuthorities());
		assertEquals(Sets.newHashSet(authority), parent.getAuthorities());

	}

	@Test
	public void testAddAuthorityToTaxonAndRelatedTaxaSynonym() {
		var authority = new Organisation();

		var accepted = new Taxon();
		accepted.setTaxonomicStatus(TaxonomicStatus.Accepted);
		var acceptedParent = new Taxon();
		accepted.setParentNameUsage(acceptedParent);

		var synonymParent = new Taxon();

		var synonym = new Taxon();
		synonym.setAcceptedNameUsage(accepted);
		accepted.setSynonymNameUsages(Sets.newHashSet(synonym));
		synonym.setParentNameUsage(synonymParent);
		synonym.addAuthorityToTaxonAndRelatedTaxa(authority);

		assertEquals(Sets.newHashSet(authority), synonym.getAuthorities());
		assertEquals(Sets.newHashSet(authority), synonym.getAcceptedNameAuthorities());
		assertEquals(Sets.newHashSet(authority), accepted.getAuthorities());
		assertEquals(Sets.newHashSet(authority), accepted.getAcceptedNameAuthorities());
		assertEquals(Sets.newHashSet(authority), acceptedParent.getAuthorities());
		assertEquals(Sets.newHashSet(), synonymParent.getAuthorities());
	}

	@Test
	public void testAddAuthorityToTaxonAndRelatedTaxaRecursive() {
		var authority = new Organisation();

		var species = new Taxon();
		species.setTaxonomicStatus(TaxonomicStatus.Accepted);
		var genus = new Taxon();
		genus.setTaxonomicStatus(TaxonomicStatus.Accepted);
		var family = new Taxon();
		
		species.setParentNameUsage(genus);
		genus.setParentNameUsage(family);

		species.addAuthorityToTaxonAndRelatedTaxa(authority);

		assertEquals(Sets.newHashSet(authority), species.getAuthorities());
		assertEquals(Sets.newHashSet(authority), genus.getAuthorities());
		assertEquals(Sets.newHashSet(authority), family.getAuthorities());
	}
}