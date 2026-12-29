@import org.powo.portal.view.ResultsPage

@param ResultsPage results

<div class="container c-results-footer ${results.showFooter() ? "" : "hidden"}">
	<div class="results-footer">
		<div class="results-footer__pagination">
			<ul class="results-footer__pagination-controls pagination">
				<li id="paginate-first">
					<a href="${results.firstPageUrl()}" data-cursor="*" data-page="0">First page</a>
				</li>
				@if(results.hasNextPage())
					<li id="paginate-next">
						<a href="${results.nextPageUrl()}" data-cursor="${results.response().getCursor()}" data-page="${results.response().getPage()}">Next</a>
					</li>
				@else
					<li id="paginate-next" class="disabled">
						<a data-cursor="${results.response().getCursor() != null ? results.response().getCursor() : "*"}" data-page="${results.response().getPage() != null ? results.response().getPage() : 1}">Next</a>
					</li>
				@endif
			</ul>
			<div class="results-footer__pagination-summary">Page ${results.response().getPage()} of ${results.response().getTotalPages()}</div>
		</div>
		<div class="results-footer__page-size">
			<label for="pageSize">Results per page:</label>
			<select id="pageSize" class="c-per-page ${results.showPageSize() ? "" : "hidden"}">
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
		</div>
	</div>
</div>
