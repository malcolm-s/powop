@import org.powo.portal.view.ResultsPage

@param ResultsPage results

<ul class="filters">
	<li>Only show</li>
	<li>
		<a class="facet accepted_names ${results.hasFilter("accepted_names") ? "selected" : ""}" data-facet="accepted_names" href="#">Accepted Names</a>
	</li>
	<li>
		<a class="facet has_images ${results.hasFilter("has_images") ? "selected" : ""}" data-facet="has_images" href="#">Images</a>
	</li>
	<li>
		<a class="facet family_f ${results.hasFilter("family_f") ? "selected" : ""}" data-facet="family_f" href="#">
			<svg class="Family results-kingdom rank_facets" xmlns:xlink="http://www.w3.org/1999/xlink">
				<use xlink:href="#Plantae-svg"></use>
			</svg>
			Families</a>
	</li>
	<li>
		<a class="facet genus_f ${results.hasFilter("genus_f") ? "selected" : ""}" data-facet="genus_f" href="#">
			<svg class="Genus results-kingdom rank_facets" xmlns:xlink="http://www.w3.org/1999/xlink">
				<use xlink:href="#Plantae-svg"></use>
			</svg>
			Genera</a>
	</li>
	<li>
		<a class="facet species_f ${results.hasFilter("species_f") ? "selected" : ""}" data-facet="species_f" href="#">
			<svg class="Species results-kingdom rank_facets" xmlns:xlink="http://www.w3.org/1999/xlink">
				<use xlink:href="#Plantae-svg"></use>
			</svg>
			Species</a>
	</li>
	<li>
		<a class="facet infraspecific_f ${results.hasFilter("infraspecific_f") ? "selected" : ""}" data-facet="infraspecific_f" href="#">
			<svg class="Infraspecific results-kingdom rank_facets" xmlns:xlink="http://www.w3.org/1999/xlink">
				<use xlink:href="#Plantae-svg"></use>
			</svg>
			Infraspecifics</a>
	</li>
</ul>
