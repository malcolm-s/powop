@import org.powo.portal.view.ResultsPage
@import org.powo.portal.view.helpers.NameHelper

@param ResultsPage results
@param NameHelper names

<main role="main" class="c-results-outer grid--columns" id="main" tabindex="-1">
	@template.portal.partials.results.results_header(results = results)
	<section class="c-results">
		<h1 class="sr-only">Search results</h1>
		@template.portal.partials.results.results_items(results = results, names = names)
		@template.portal.partials.results.results_pagination(results = results)
	</section>
</main>
