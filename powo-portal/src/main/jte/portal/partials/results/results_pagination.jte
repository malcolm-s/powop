@import org.powo.portal.view.ResultsPage

@param ResultsPage results

<div class="container c-results-footer ${results.showFooter() ? "" : "hidden"}">
	<div class="results-footer">
		<div class="results-footer__pagination">
			<ul class="results-footer__pagination-controls pagination">
				<li id="paginate-first">
					<a href="${results.firstPageUrl()}">First page</a>
				</li>
				@if(results.hasNextPage())
					<li id="paginate-next">
						<a href="${results.nextPageUrl()}">Next</a>
					</li>
				@else
					<li id="paginate-next" class="disabled">
						<a>Next</a>
					</li>
				@endif
			</ul>
			<div class="results-footer__pagination-summary">Page ${results.response().getPage()} of ${results.response().getTotalPages()}</div>
		</div>
		<form method="get" action="/results" class="results-footer__page-size">
			@for(var entry : results.queryParams().entrySet())
				<input type="hidden" name="${entry.getKey()}" value="${entry.getValue()}" />
			@endfor
			<label for="pageSize">Results per page:</label>
			<select id="pageSize" name="page.size" class="c-per-page">
				@if(results.isPerPage(24))
					<option value="24" selected>24</option>
				@else
					<option value="24">24</option>
				@endif
				@if(results.isPerPage(120))
					<option value="120" selected>120</option>
				@else
					<option value="120">120</option>
				@endif
				@if(results.isPerPage(480))
					<option value="480" selected>480</option>
				@else
					<option value="480">480</option>
				@endif
			</select>
			<button type="submit" class="btn btn-default">Show</button>
		</form>
	</div>
</div>
