package org.powo.portal.view;

import java.util.List;

/**
 * One page of accepted taxa at a browse rank.
 */
public record BrowsePage(List<BrowseLink> links, int page, int totalPages, long total) {
}
