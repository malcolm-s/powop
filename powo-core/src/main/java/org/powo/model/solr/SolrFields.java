package org.powo.model.solr;

import com.google.common.collect.ImmutableSet;

/**
 * Solr field groups used to build search queries.
 */
public final class SolrFields {

	public static final ImmutableSet<String> ALL_NAMES = ImmutableSet.<String>of(
			"taxon.scientific_name_s_lower",
			"taxon.synonyms_ss_lower",
			"taxon.family_s_lower",
			"taxon.genus_s_lower",
			"taxon.specific_epithet_s_lower",
			"taxon.vernacular_names_t");

	public static final ImmutableSet<String> CHARACTERISTICS = ImmutableSet.<String>of(
			"taxon.description_appearance_t",
			"taxon.description_inflorescence_t",
			"taxon.description_fruit_t",
			"taxon.description_leaves_t",
			"taxon.description_flower_t",
			"taxon.description_seed_t",
			"taxon.description_vegitativePropagation_t");

	public static final ImmutableSet<String> MAIN = new ImmutableSet.Builder<String>()
			.addAll(ALL_NAMES)
			.addAll(CHARACTERISTICS)
			.add("taxon.distribution_ss_lower")
			.add("taxon.name_published_in_s_lower")
			.add("taxon.scientific_name_authorship_t")
			.add("taxon.description_use_t")
			.add("taxon.description_general_t")
			.build();

	private SolrFields() {
	}
}
