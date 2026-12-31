@import org.powo.portal.search.SearchForm
@import org.powo.portal.view.ResultsPage

@param ResultsPage results
@param SearchForm search

<div class="container">
	@template.portal.partials.results.results_filters(results = results)

	<div class="navbar navbar-default">
		<div class="total-results inline-block">
			@template.portal.partials.results.results_count(results = results)
		</div>

		<div class="navbar-header">
			<button type="button" class="navbar-toggle collapsed" data-toggle="collapse" data-target="#results-header-filters" aria-expanded="false" aria-controls="results-header-filters">
				<span class="sr-only">Filter menu</span>
				<span class="icon-bar"></span>
				<span class="icon-bar"></span>
				<span class="icon-bar"></span>
			</button>
		</div>

		<div id="results-header-filters" class="search-bar navbar-right collapse navbar-collapse">
			@template.portal.partials.results.results_filters(results = results)
			<ul class="nav navbar-nav">
				<li class="dropdown sort-menu">
					<button class="dropdown-toggle" data-toggle="dropdown" aria-haspopup="true" aria-expanded="false">Sort by <span class="caret"></span></button>
					<ul id="sort_dropdown" class="dropdown-menu">
						<li><a id="relevance" class="sort_options ${results.isSort("relevance") ? "selected" : ""}" href="${results.sortUrl("relevance")}">Sort by relevance</a></li>
						<li><a id="name_asc" class="sort_options ${results.isSort("name_asc") ? "selected" : ""}" href="${results.sortUrl("name_asc")}">Sort A-Z</a></li>
						<li><a id="name_desc" class="sort_options ${results.isSort("name_desc") ? "selected" : ""}" href="${results.sortUrl("name_desc")}">Sort Z-A</a></li>
					</ul>
				</li>
				<li class="layout-toggle">
					<div class="btn-group" role="group" aria-label="...">
						<a id="grid_view" aria-label="grid view" class="btn btn-default navbar-btn search_view ${results.isLayout("grid") ? "selected" : ""}" href="${results.layoutUrl("grid")}">
							<span class="glyphicon glyphicon-th" aria-hidden="true"></span>
						</a>
						<a id="list_view" aria-label="list view" class="btn btn-default navbar-btn search_view ${results.isLayout("list") ? "selected" : ""}" href="${results.layoutUrl("list")}">
							<span class="glyphicon glyphicon-th-list" aria-hidden="true"></span>
						</a>
					</div>
				</li>
			</ul>
			<p class="sr-only js-view-mode" aria-live="polite">Viewing in ${results.isLayout("list") ? "list" : "grid"} mode</p>
		</div>
	</div>

	<form class="results__advanced-search form-inline--advanced-search" role="search" method="get" action="/results">
		<input type="hidden" name="q" value="${search.q()}">
		@template.portal.partials.advanced_search(search = search)
	</form>
</div>
