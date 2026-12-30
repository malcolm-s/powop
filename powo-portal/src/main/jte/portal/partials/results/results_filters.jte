@import org.powo.portal.view.ResultsPage

@param ResultsPage results

<ul class="filters">
	<li>Only show</li>
	<li>
		<a class="facet accepted_names ${results.hasFilter("accepted_names") ? "selected" : ""}" href="${results.filterUrl("accepted_names")}">Accepted Names</a>
	</li>
	<li>
		<a class="facet has_images ${results.hasFilter("has_images") ? "selected" : ""}" href="${results.filterUrl("has_images")}">Images</a>
	</li>
	<li>
		<a class="facet family_f ${results.hasFilter("family_f") ? "selected" : ""}" href="${results.filterUrl("family_f")}">
			<svg class="Family results-kingdom rank_facets" xmlns:xlink="http://www.w3.org/1999/xlink">
				<use xlink:href="#Plantae-svg"></use>
			</svg>
			Families</a>
	</li>
	<li>
		<a class="facet genus_f ${results.hasFilter("genus_f") ? "selected" : ""}" href="${results.filterUrl("genus_f")}">
			<svg class="Genus results-kingdom rank_facets" xmlns:xlink="http://www.w3.org/1999/xlink">
				<use xlink:href="#Plantae-svg"></use>
			</svg>
			Genera</a>
	</li>
	<li>
		<a class="facet species_f ${results.hasFilter("species_f") ? "selected" : ""}" href="${results.filterUrl("species_f")}">
			<svg class="Species results-kingdom rank_facets" xmlns:xlink="http://www.w3.org/1999/xlink">
				<use xlink:href="#Plantae-svg"></use>
			</svg>
			Species</a>
	</li>
	<li>
		<a class="facet infraspecific_f ${results.hasFilter("infraspecific_f") ? "selected" : ""}" href="${results.filterUrl("infraspecific_f")}">
			<svg class="Infraspecific results-kingdom rank_facets" xmlns:xlink="http://www.w3.org/1999/xlink">
				<use xlink:href="#Plantae-svg"></use>
			</svg>
			Infraspecifics</a>
	</li>
</ul>
