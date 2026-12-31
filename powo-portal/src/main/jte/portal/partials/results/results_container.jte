@import org.powo.portal.search.SearchForm
@import org.powo.portal.view.ResultsPage
@import org.powo.portal.view.helpers.NameHelper

@param ResultsPage results
@param SearchForm search
@param NameHelper names

<main role="main" class="c-results-outer grid--columns" id="main" tabindex="-1">
	@template.portal.partials.results.results_header(results = results, search = search)
	<section class="c-results">
		<h1 class="sr-only">Search results</h1>
		@template.portal.partials.results.results_items(results = results, names = names)
		@template.portal.partials.results.results_pagination(results = results)
	</section>
</main>
