package org.powo.portal.view;

/**
 * A taxon name and the search results link for all taxa below that name.
 */
public record BrowseLink(String name, String url) {
}
