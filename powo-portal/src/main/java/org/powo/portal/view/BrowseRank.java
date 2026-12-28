package org.powo.portal.view;

/**
 * A taxonomic level that the browse page can list.
 */
public enum BrowseRank {
	FAMILY("family_f", "family", "/browse", "site.browse.title"),
	GENUS("genus_f", "genus", "/browse/genus", "site.browse.genus.title");

	private final String filter;
	private final String searchField;
	private final String path;
	private final String titleKey;

	BrowseRank(String filter, String searchField, String path, String titleKey) {
		this.filter = filter;
		this.searchField = searchField;
		this.path = path;
		this.titleKey = titleKey;
	}

	public String filter() {
		return filter;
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
