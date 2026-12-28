package org.powo.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Set;

import org.gbif.ecat.voc.Rank;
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
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@ExtendWith(SpringExtension.class)
@DataJpaTest(showSql = false)
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Transactional(propagation = Propagation.NOT_SUPPORTED)
public class TaxonBrowseQueryIntegrationTest {

	private static final List<TaxonomicStatus> ACCEPTED = List.of(
			TaxonomicStatus.Accepted, TaxonomicStatus.PartiallyAccepted);
	private static final String COLPLANTA = "UsefulPlantsAndFungiOfColombia";

	@Autowired
	private TaxonRepository taxons;

	@Autowired
	private DataManagementSupport data;

	@BeforeEach
	public void setUp() {
		var colplanta = data.createSource(COLPLANTA, "http://example.org/colplanta", "ColPlantA");

		family("Fabaceae", "browse-fabaceae", TaxonomicStatus.Accepted, "Plantae");
		family("bromeliaceae", "browse-bromeliaceae", TaxonomicStatus.Accepted, "Plantae");
		family("Plantaginaceae", "browse-plantaginaceae", TaxonomicStatus.Accepted, "Plantae");
		family("Poaceae", "browse-poaceae", TaxonomicStatus.Accepted, "Plantae");
		family("Acanthaceae", "browse-acanthaceae", TaxonomicStatus.PartiallyAccepted, "Plantae");
		family("Synonymaceae", "browse-synonymaceae", TaxonomicStatus.Synonym, "Plantae");
		family("Fungiidae", "browse-fungiidae", TaxonomicStatus.Accepted, "Fungi");
		family(null, "browse-no-name", TaxonomicStatus.Accepted, "Plantae");

		var orgus = genus("Orgus", "browse-orgus", "Fungi");
		orgus.getAuthorities().add(colplanta);
		genus("Colombianus", "browse-colombianus", "Plantae", Location.CLM_OO);
		genus("Extraneus", "browse-extraneus", "Plantae", Location.BRAZIL);
		genus("Americanus", "browse-americanus", "Plantae", Location.SOUTHERN_AMERICA);
		genus("Fungus", "browse-fungus", "Fungi", Location.CLM);
		data.save();
	}

	@AfterEach
	public void tearDown() {
		data.clear();
	}

	@Test
	public void findAcceptedNamesInKingdomReturnsFamiliesInAlphabeticalOrder() {
		var results = taxons.findAcceptedNamesInKingdom(
				Rank.FAMILY, ACCEPTED, "Plantae", PageRequest.of(0, 50));

		assertEquals(List.of("Acanthaceae", "bromeliaceae", "Fabaceae", "Plantaginaceae", "Poaceae"),
				results.getContent());
		assertEquals(5, results.getTotalElements());
	}

	@Test
	public void findAcceptedNamesInKingdomAppliesPaging() {
		var first = taxons.findAcceptedNamesInKingdom(
				Rank.FAMILY, ACCEPTED, "Plantae", PageRequest.of(0, 2));
		var second = taxons.findAcceptedNamesInKingdom(
				Rank.FAMILY, ACCEPTED, "Plantae", PageRequest.of(1, 2));

		assertEquals(List.of("Acanthaceae", "bromeliaceae"), first.getContent());
		assertEquals(5, first.getTotalElements());
		assertEquals(List.of("Fabaceae", "Plantaginaceae"), second.getContent());
	}

	@Test
	public void findAcceptedNamesForSiteMatchesOrganisationOrKingdomLocation() {
		var locations = Set.of(Location.CLM, Location.CLM_OO,
				Location.WESTERN_SOUTH_AMERICA, Location.SOUTHERN_AMERICA);

		var plantae = taxons.findAcceptedNamesForSite(
				Rank.GENUS, ACCEPTED, "Plantae", COLPLANTA, locations, PageRequest.of(0, 50));
		assertEquals(List.of("Americanus", "Colombianus", "Orgus"), plantae.getContent());
		assertEquals(3, plantae.getTotalElements());

		var fungi = taxons.findAcceptedNamesForSite(
				Rank.GENUS, ACCEPTED, "Fungi", COLPLANTA, locations, PageRequest.of(0, 50));
		assertEquals(List.of("Fungus", "Orgus"), fungi.getContent());
		assertEquals(2, fungi.getTotalElements());
	}

	private void family(String name, String identifier, TaxonomicStatus status, String kingdom) {
		var taxon = data.createTaxon(name, identifier, null, null, "Testaceae", null, new Location[] {});
		taxon.setTaxonRank(Rank.FAMILY);
		taxon.setTaxonomicStatus(status);
		taxon.setKingdom(kingdom);
	}

	private Taxon genus(String name, String identifier, String kingdom, Location... locations) {
		var taxon = data.createTaxon(name, identifier, null, null, "Testaceae", null, locations);
		taxon.setTaxonRank(Rank.GENUS);
		taxon.setTaxonomicStatus(TaxonomicStatus.Accepted);
		taxon.setKingdom(kingdom);
		return taxon;
	}
}
