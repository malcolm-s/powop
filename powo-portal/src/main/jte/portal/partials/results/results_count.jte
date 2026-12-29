@import org.powo.portal.view.ResultsPage

@param ResultsPage results

<div role="alert" class="results-count">
@if(results.hasResults())
	${results.response().getTotalResults()}
	results
	<span class="sr-only" aria-live="polite">Sorted ${results.sortDescription()}
	@if(!results.filterDescriptions().isEmpty())
		Filtered by
		@for(var i = 0; i < results.filterDescriptions().size(); i++)
			@if(i == results.filterDescriptions().size() - 1)and @endif
			${results.filterDescriptions().get(i)}@if(i < results.filterDescriptions().size() - 1), @endif
		@endfor
	@endif
	</span>
@else
	no results
@endif
</div>
