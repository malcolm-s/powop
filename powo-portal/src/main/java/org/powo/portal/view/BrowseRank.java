package org.powo.portal.view;

import org.gbif.ecat.voc.Rank;

/**
 * A taxonomic level that the browse page can list.
 */
public enum BrowseRank {
	FAMILY(Rank.FAMILY, "family", "/browse", "site.browse.title"),
	GENUS(Rank.GENUS, "genus", "/browse/genus", "site.browse.genus.title");

	private final Rank taxonRank;
	private final String searchField;
	private final String path;
	private final String titleKey;

	BrowseRank(Rank taxonRank, String searchField, String path, String titleKey) {
		this.taxonRank = taxonRank;
		this.searchField = searchField;
		this.path = path;
		this.titleKey = titleKey;
	}

	public Rank taxonRank() {
		return taxonRank;
	}

	public String searchField() {
		return searchField;
	}

	public String path() {
		return path;
	}

	public String titleKey() {
		return titleKey;
	}
}
