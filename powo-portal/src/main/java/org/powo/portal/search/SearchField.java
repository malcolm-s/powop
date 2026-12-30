package org.powo.portal.search;

import java.util.List;

import org.powo.model.solr.SolrFields;

/**
 * Search fields that users can fill in in the advanced search form.
 */
public enum SearchField {
	NAME("name", "Scientific name", List.of("taxon.scientific_name_s_lower")),
	FAMILY("family", "Family", List.of("taxon.family_s_lower")),
	GENUS("genus", "Genus", List.of("taxon.genus_s_lower")),
	SPECIES("species", "Species", List.of("taxon.specific_epithet_s_lower")),
	AUTHOR("author", "Author", List.of("taxon.scientific_name_authorship_t")),
	COMMON_NAME("commonName", "Common name", List.of("taxon.vernacular_names_t")),
	LOCATION("location", "Location", List.of("taxon.distribution_ss_lower")),
	CHARACTERISTIC("characteristic", "Characteristic", List.copyOf(SolrFields.CHARACTERISTICS)),
	USE("use", "Use", List.of("taxon.description_use_t"));

	private final String param;
	private final String label;
	private final List<String> fields;

	SearchField(String param, String label, List<String> fields) {
		this.param = param;
		this.label = label;
		this.fields = fields;
	}

	public String param() {
		return param;
	}

	public String label() {
		return label;
	}

	public List<String> solrFields() {
		return fields;
	}
}
