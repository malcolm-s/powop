package org.powo.model.solr;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.contains;

import java.util.Arrays;
import java.util.HashSet;
import java.util.TreeSet;
import java.util.stream.Collectors;

import org.apache.commons.beanutils.BeanUtils;
import org.gbif.ecat.voc.Rank;
import org.powo.model.constants.TaxonomicStatus;
import org.powo.model.registry.Organisation;
import org.junit.jupiter.api.Test;
import org.powo.api.job.WCSPTerm;
import org.powo.model.Description;
import org.powo.model.Distribution;
import org.powo.model.Image;
import org.powo.model.MeasurementOrFact;
import org.powo.model.Reference;
import org.powo.model.Taxon;
import org.powo.model.constants.DescriptionType;
import org.powo.model.constants.Location;
import org.powo.model.constants.MeasurementUnit;
import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableSet;
import com.google.common.collect.Sets;

public class TaxonSolrInputDocumentTest {

	private class TestCase {
		public Rank rank;
		public String solrFieldName;
		public Description description;

		public TestCase withRank(Rank rank) {
			this.rank = rank;
			return this;
		}

		public TestCase andSolrFieldName(String fieldName) {
			this.solrFieldName = fieldName;
			return this;
		}

		public TestCase withDescription(String description, DescriptionType... types) {
			this.description = new Description();
			this.description.setDescription(description);
			this.description.setTypes(new TreeSet<>(Arrays.asList(types)));
			return this;
		}
	}

	private TestCase[] higerOrderTestCases = {
			new TestCase().withRank(Rank.FAMILY).andSolrFieldName("taxon.family_s_lower"),
			new TestCase().withRank(Rank.Subfamily).andSolrFieldName("taxon.subfamily_s_lower"),
			new TestCase().withRank(Rank.GENUS).andSolrFieldName("taxon.genus_s_lower"),
			new TestCase().withRank(Rank.Tribe).andSolrFieldName("taxon.tribe_s_lower"),
			new TestCase().withRank(Rank.Subtribe).andSolrFieldName("taxon.subtribe_s_lower"),
	};

	@Test
	public void higherOrderTaxa() throws Exception {
		for(var test : higerOrderTestCases) {
			testIndexRank(test);
		}
	}

	@Test
	public void simpleStringMappings() throws Exception {
		var fields = new String[] {
				"taxon.infraspecific_epithet_s_lower",
				"taxon.kingdom_s_lower",
				"taxon.order_s_lower",
				"taxon.scientific_name_authorship_t",
				"taxon.scientific_name_s_lower",
				"taxon.specific_epithet_s_lower",
		};

		for(var field : fields) {
			var taxon = new Taxon();
			var taxonField = TaxonSolrInputDocument.solrFieldToProperty(field);
			var expected = "Test Property " + taxonField;
			BeanUtils.setProperty(taxon, taxonField, expected);

			var doc = new TaxonSolrInputDocument(taxon).build();

			assertTrue(doc.containsKey(field), "Expected " + field);
			assertEquals(expected, doc.getFieldValue(field));
		}
	}

	@Test
	public void taxonRank() {
		var taxon = new Taxon();
		taxon.setTaxonRank(Rank.KINGDOM);
		var doc = new TaxonSolrInputDocument(taxon).build();

		var field = "taxon.rank_s_lower";
		assertTrue(doc.containsKey(field), "Expected " + field);
		assertEquals(Rank.KINGDOM.toString(), doc.getFieldValue(field));
	}

	@Test
	public void taxonomicStatus() {
		var taxon = new Taxon();
		taxon.setTaxonomicStatus(TaxonomicStatus.Doubtful);
		var doc = new TaxonSolrInputDocument(taxon).build();

		var field = "taxon.taxonomic_status_s_lower";
		assertTrue(doc.containsKey(field), "Expected " + field);
		assertEquals(TaxonomicStatus.Doubtful.toString(), doc.getFieldValue(field));
	}

	@Test
	public void descriptions() throws Exception {
		// solr field names need to match those in suggester definitions in solrconfig.xml
		var descriptionTests = new TestCase[] {
				new TestCase().withDescription("Appearance description", DescriptionType.morphologyGeneral).andSolrFieldName("taxon.description_appearance_t"),
				new TestCase().withDescription("Flower description", DescriptionType.morphologyReproductiveFlower).andSolrFieldName("taxon.description_flower_t"),
				new TestCase().withDescription("Leaf description", DescriptionType.morphologyLeaf).andSolrFieldName("taxon.description_leaf_t"),
				new TestCase().withDescription("Inflorescence description", DescriptionType.morphologyReproductiveInflorescence).andSolrFieldName("taxon.description_inflorescence_t"),
				new TestCase().withDescription("Fruit description", DescriptionType.morphologyReproductiveFruit).andSolrFieldName("taxon.description_fruit_t"),
				new TestCase().withDescription("Seed description", DescriptionType.morphologyReproductiveSeed).andSolrFieldName("taxon.description_seed_t"),
				new TestCase().withDescription("Cloning description", DescriptionType.vegetativeMultiplication).andSolrFieldName("taxon.description_vegitativePropagation_t"),
				new TestCase().withDescription("Use description", DescriptionType.useAnimalFoodHerbage).andSolrFieldName("taxon.description_use_t")
		};

		for(var test : descriptionTests) {
			var taxon = new Taxon();
			taxon.setDescriptions(ImmutableSet.<Description>of(test.description));
			var doc = new TaxonSolrInputDocument(taxon).build();
			assertTrue(doc.containsKey(test.solrFieldName), "Expected " + test.solrFieldName);
			assertEquals(test.description.getDescription(), doc.getFieldValue(test.solrFieldName));
		}
	}

	@Test
	public void measurements() {
		var measurement = new MeasurementOrFact();
		measurement.setMeasurementUnit(MeasurementUnit.METERS);
		measurement.setMeasurementType(WCSPTerm.Lifeform);
		measurement.setMeasurementValue("42");
		var taxon = new Taxon();
		taxon.setMeasurementsOrFacts(ImmutableSet.<MeasurementOrFact>of(measurement));

		var doc = new TaxonSolrInputDocument(taxon).build();
		var expected = "taxon.measurement_lifeform_ds";

		assertTrue(doc.containsKey(expected), "Expected " + expected);
		assertEquals(42.0, doc.getFieldValue(expected));
	}

	@Test
	public void facts() {
		var measurement = new MeasurementOrFact();
		measurement.setMeasurementType(WCSPTerm.Habitat);
		measurement.setMeasurementValue("Xeric Scrubland");
		var taxon = new Taxon();
		taxon.setMeasurementsOrFacts(ImmutableSet.<MeasurementOrFact>of(measurement));

		var doc = new TaxonSolrInputDocument(taxon).build();
		var expected = "taxon.fact_habitat_ss";

		assertTrue(doc.containsKey(expected), "Expected " + expected);
		assertEquals("Xeric Scrubland", doc.getFieldValue(expected));
	}

	private String[] expectedDistributionKeys = {"taxon.distribution_ss_lower"};
	@Test
	public void level0Distribution() {
		var level0 = new Distribution();
		level0.setLocation(Location.ANTARCTICA);

		var taxon = new Taxon();
		taxon.setDistribution(ImmutableSet.<Distribution>of(level0));

		var doc = new TaxonSolrInputDocument(taxon).build();

		for(var expectedKey : expectedDistributionKeys) {
			assertTrue(doc.containsKey(expectedKey), "Expected " + expectedKey);
		}

		// All subregions (level 1, 2, 3) should be indexed
		var expectedLocationNames = new String[] {
				"Amsterdam-St.Paul Is.",
				"Antarctic",
				"Antarctic Continent",
				"Antarctica",
				"Bouvet I.",
				"Crozet Is.",
				"Falkland Is.",
				"Heard-McDonald Is.",
				"Kerguelen",
				"Macquarie Is.",
				"Marion-Prince Edward Is.",
				"South Georgia",
				"South Sandwich Is.",
				"Subantarctic Islands",
				"Tristan da Cunha"
		};

		var actualLocationNames = doc.getFieldValues(expectedDistributionKeys[0]);
		var sortedLocationNames = actualLocationNames.stream().sorted().collect(Collectors.toList());

		assertThat(sortedLocationNames, contains(expectedLocationNames));
	}

	@Test
	public void level1Distribution() {
		var level1 = new Distribution();
		level1.setLocation(Location.SUBANTARCTIC_ISLANDS);

		var taxon = new Taxon();
		taxon.setDistribution(ImmutableSet.<Distribution>of(level1));

		var doc = new TaxonSolrInputDocument(taxon).build();

		for(var expectedKey : expectedDistributionKeys) {
			assertTrue(doc.containsKey(expectedKey), "Expected " + expectedKey);
		}

		// All subregions (level 2, 3) should be indexed, plus parent regions to level 0
		var expectedLocationNames = new String[] {
				"Amsterdam-St.Paul Is.",
				"Antarctic",
				"Bouvet I.",
				"Crozet Is.",
				"Falkland Is.",
				"Heard-McDonald Is.",
				"Kerguelen",
				"Macquarie Is.",
				"Marion-Prince Edward Is.",
				"South Georgia",
				"South Sandwich Is.",
				"Subantarctic Islands",
				"Tristan da Cunha"
		};

		var actualLocationNames = doc.getFieldValues(expectedDistributionKeys[0]);
		var sortedLocationNames = actualLocationNames.stream().sorted().collect(Collectors.toList());

		assertThat(sortedLocationNames, contains(expectedLocationNames));
	}

	@Test
	public void level2Distribution() {
		var level2 = new Distribution();
		level2.setLocation(Location.SSA);

		var taxon = new Taxon();
		taxon.setDistribution(ImmutableSet.<Distribution>of(level2));

		var doc = new TaxonSolrInputDocument(taxon).build();

		for(var expectedKey : expectedDistributionKeys) {
			assertTrue(doc.containsKey(expectedKey), "Expected " + expectedKey);
		}

		// All subregions (level 3) should be indexed, plus parent regions to level 0
		var expectedLocationNames = new String[] {
				"Antarctic", "South Sandwich Is.","Subantarctic Islands"
		};

		var actualLocationNames = doc.getFieldValues(expectedDistributionKeys[0]);
		var sortedLocationNames = actualLocationNames.stream().sorted().collect(Collectors.toList());

		assertThat(sortedLocationNames, contains(expectedLocationNames));
	}

	@Test
	public void level3Distribution() {
		var level3 = new Distribution();
		level3.setLocation(Location.SSA_OO);

		var taxon = new Taxon();
		taxon.setDistribution(ImmutableSet.<Distribution>of(level3));

		var doc = new TaxonSolrInputDocument(taxon).build();

		for(var expectedKey : expectedDistributionKeys) {
			assertTrue(doc.containsKey(expectedKey), "Expected " + expectedKey);
		}

		// All parent regions to level 0 should be indexed
		var expectedLocationNames = new String[] {
				"Antarctic", "South Sandwich Is.","Subantarctic Islands"
		};

		var actualLocationNames = doc.getFieldValues(expectedDistributionKeys[0]);
		var sortedLocationNames = actualLocationNames.stream().sorted().collect(Collectors.toList());

		assertThat(sortedLocationNames, contains(expectedLocationNames));
	}

	@Test
	public void testIndexingSynonymDataUnderAcceptedName() {
		var taxon = new Taxon();
		var synonym = new Taxon();
		var description = buildDescription("Blarg", DescriptionType.general);
		var image = new Image();

		synonym.setDescriptions(ImmutableSet.<Description>of(description));
		synonym.setImages(ImmutableList.<Image>of(image));
		synonym.setTaxonomicStatus(TaxonomicStatus.Synonym);
		synonym.setAcceptedNameUsage(taxon);
		taxon.setSynonymNameUsages(ImmutableSet.<Taxon>of(synonym));

		var taxonDoc = new TaxonSolrInputDocument(taxon).build();
		var synonymDoc = new TaxonSolrInputDocument(synonym).build();
		assertTrue(taxonDoc.containsKey("taxon.description_t"), "Expected taxon.description_t");
		assertTrue((Boolean)taxonDoc.getFieldValue("taxon.descriptions_not_empty_b"), "Expected taxon.descriptions_not_empty_b to be true");
		assertTrue((Boolean)taxonDoc.getFieldValue("taxon.images_not_empty_b"), "Expected taxon.images_not_empty_b to be true");

		assertFalse(synonymDoc.containsKey("taxon.description_t"), "Didn't expect taxon.description_t");
		assertFalse((Boolean)synonymDoc.getFieldValue("taxon.descriptions_not_empty_b"), "Expected taxon.descriptions_not_empty_b to be false");
		assertFalse((Boolean)synonymDoc.getFieldValue("taxon.images_not_empty_b"), "Expected taxon.images_not_empty_b to be false");
	}

	@Test
	public void testScientificNameSortUsesLowerCaseName() {
		var taxon = new Taxon();
		taxon.setScientificName("Asteraceae");
		var doc = new TaxonSolrInputDocument(taxon).build();

		assertEquals("asteraceae", doc.getFieldValue("taxon.scientific_name_sort_s"));
	}

	@Test
	public void testScientificNameSortIsMissingWhenNameIsNull() {
		var taxon = new Taxon();
		var doc = new TaxonSolrInputDocument(taxon).build();

		assertFalse(doc.containsKey("taxon.scientific_name_sort_s"));
	}

	@Test
	public void testFamilySortable() {
		var taxon = new Taxon();
		taxon.setTaxonRank(Rank.FAMILY);
		taxon.setFamily("Asteraceae");
		taxon.setScientificName("Asteraceae");
		var doc = new TaxonSolrInputDocument(taxon).build();

		assertEquals("325Asteraceae", doc.getFieldValue("sortable"));
	}

	@Test
	public void testGenusSortable() {
		var taxon = new Taxon();
		taxon.setTaxonRank(Rank.GENUS);
		taxon.setFamily("Asteraceae");
		taxon.setScientificName("Echinacea");
		var doc = new TaxonSolrInputDocument(taxon).build();

		assertEquals("425AsteraceaeEchinacea", doc.getFieldValue("sortable"));
	}

	@Test
	public void testBinomialSortable() {
		var taxon = new Taxon();
		taxon.setTaxonRank(Rank.SPECIES);
		taxon.setFamily("Asteraceae");
		taxon.setScientificName("Echinacea purpurea");
		var doc = new TaxonSolrInputDocument(taxon).build();

		assertEquals("600AsteraceaeEchinaceapurpurea", doc.getFieldValue("sortable"));
	}

	@Test
	public void testTrinomialSortable() {
		var taxon = new Taxon();
		taxon.setTaxonRank(Rank.Form);
		taxon.setFamily("Asteraceae");
		taxon.setScientificName("Hieracium sabaudum f. bladonii");
		var doc = new TaxonSolrInputDocument(taxon).build();

		assertEquals("750AsteraceaeHieraciumsabaudumf.bladonii", doc.getFieldValue("sortable"));
	}

	@Test
	public void testMultipleSources() {
		var taxonAuthority = new Organisation();
		taxonAuthority.setTitle("World Checklist");
		taxonAuthority.setIdentifier("WorldChecklist");

		var referenceAuthority = new Organisation();
		taxonAuthority.setTitle("ColPlantA");
		referenceAuthority.setIdentifier("ColPlantA");

		var taxon = new Taxon();
		taxon.setAuthority(taxonAuthority);
		var authorities = Sets.newHashSet(taxonAuthority, referenceAuthority);
		taxon.setAuthorities(authorities);
		taxon.setKingdom("Plantae");
		var doc = new TaxonSolrInputDocument(taxon).build();

		var expectedSources = Sets.newHashSet("WorldChecklist", "ColPlantA");
		var expectedContext = Sets.newHashSet("WorldChecklist", "ColPlantA", "Plantae");

		assertEquals(expectedSources, doc.getFieldValues("searchable.sources_ss"));
		assertEquals(expectedContext, doc.getFieldValues("searchable.context_ss"));
	}

	@Test
	public void testDuplicateSources() {
		var taxonAuthority = new Organisation();
		taxonAuthority.setIdentifier("ColPlantA");

		var referenceAuthority = new Organisation();
		referenceAuthority.setIdentifier("ColPlantA");

		var reference = new Reference();
		reference.setAuthority(referenceAuthority);

		var references = new HashSet<Reference>();
		references.add(reference);

		var taxon = new Taxon();
		taxon.setAuthority(taxonAuthority);
		taxon.setReferences(references);
		var authorities = Sets.newHashSet(taxonAuthority, taxonAuthority, referenceAuthority);
		taxon.setAuthorities(authorities);
		taxon.setKingdom("Plantae");
		var doc = new TaxonSolrInputDocument(taxon).build();

		var expectedSources = Sets.newHashSet("ColPlantA");
		var expectedContext = Sets.newHashSet("ColPlantA", "Plantae");

		assertEquals(expectedSources, doc.getFieldValues("searchable.sources_ss"));
		assertEquals(expectedContext, doc.getFieldValues("searchable.context_ss"));
	}

	@Test
	public void testCombinedSources() {
		var acceptedAuthority = new Organisation();
		acceptedAuthority.setIdentifier("WorldChecklist");

		var accepted = new Taxon();
		accepted.setAuthorities(Sets.newHashSet(acceptedAuthority));

		var taxonAuthority = new Organisation();
		taxonAuthority.setIdentifier("ColPlantA");

		var taxon = new Taxon();
		taxon.setAuthority(taxonAuthority);
		taxon.setAuthorities(Sets.newHashSet(taxonAuthority));
		taxon.setKingdom("Plantae");
		taxon.setAcceptedNameUsage(accepted);

		var doc = new TaxonSolrInputDocument(taxon).build();

		var expectedSources = Sets.newHashSet("ColPlantA", "WorldChecklist");
		var expectedContext = Sets.newHashSet("ColPlantA", "WorldChecklist", "Plantae");

		assertEquals(expectedSources, doc.getFieldValues("searchable.sources_ss"));
		assertEquals(expectedContext, doc.getFieldValues("searchable.context_ss"));
	}

	private Description buildDescription(String description, DescriptionType... types) {
		var desc = new Description();
		desc.setDescription(description);
		desc.setTypes(new TreeSet<>(Arrays.asList(types)));
		return desc;
	}


	private void testIndexRank(TestCase test) {
		var family = new Taxon();
		family.setTaxonRank(test.rank);
		family.setScientificName(test.rank + ": Orchidacae");

		var doc = new TaxonSolrInputDocument(family).build();

		assertTrue(doc.containsKey(test.solrFieldName), "Expected " + test.solrFieldName);
		assertEquals(test.rank + ": Orchidacae", doc.getFieldValue(test.solrFieldName));
	}
}
