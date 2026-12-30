@import org.powo.portal.search.SearchForm

@param SearchForm search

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
	<details class="advanced-search" open="${search.hasAdvanced()}">
		<summary>Advanced search</summary>
		<div class="advanced-search__fields">
			@for(var field : search.advancedFields())
			<div class="form-group">
				<label for="search-${field.param()}">${field.label()}</label>
				<input id="search-${field.param()}" name="${field.param()}" type="text" class="form-control" value="${field.value()}">
			</div>
			@endfor
			<button type="submit" class="btn btn-default">Search</button>
		</div>
	</details>
</form>
