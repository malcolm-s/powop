@import org.powo.portal.search.SearchForm

@param SearchForm search
@param boolean showAdvanced

<form id="search_box" class="form-inline--search" role="search" method="get" action="/results">
	<div class="input-group">
		<label for="refine" class="sr-only">Search</label>
		<input id="refine" name="q" type="search" class="form-control refine" placeholder="Search by keyword" value="${search.q()}" autocomplete="off">
		<div class="input-group-btn">
			<button type="submit" class="btn btn-default" id="search-button" aria-label="search">
				<span class="glyphicon glyphicon-search"></span>
			</button>
		</div>
	</div>
	@if(showAdvanced)
		@template.portal.partials.advanced_search(search = search)
	@endif
</form>
