@import org.powo.portal.search.SearchForm

@param SearchForm search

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
