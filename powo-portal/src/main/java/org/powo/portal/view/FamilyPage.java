package org.powo.portal.view;

import java.util.List;

/**
 * One page of accepted families.
 */
public record FamilyPage(List<FamilyLink> families, int page, int totalPages, long totalFamilies) {
}
