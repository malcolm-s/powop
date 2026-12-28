package org.powo.site;

import java.util.HashSet;
import java.util.Set;

import org.powo.model.constants.Location;

/**
 * Criteria for the lists on the browse pages. These lists come from the
 * database.
 *
 * A taxon is on a site when it belongs to the site organisation, or when it
 * has the site kingdom and occurs in the site locations. The locations include
 * the parents and children of Colombia, as the Solr distribution field does.
 */
public record BrowseFilter(String kingdom, String organisationIdentifier, Set<Location> locations) {

	public static BrowseFilter forKingdom(String kingdom) {
		return new BrowseFilter(kingdom, null, Set.of());
	}

	public static BrowseFilter forColombianSite(String kingdom, String organisationIdentifier) {
		var locations = new HashSet<Location>();
		locations.add(Location.CLM);
		locations.addAll(Location.CLM.getAllParents());
		locations.addAll(Location.CLM.getAllChildren());
		return new BrowseFilter(kingdom, organisationIdentifier, Set.copyOf(locations));
	}
}
