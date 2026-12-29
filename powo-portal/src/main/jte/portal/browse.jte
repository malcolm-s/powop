@import java.util.List
@import org.powo.portal.view.BrowseLink
@import org.powo.portal.view.BrowseRank
@import org.powo.portal.view.PortalPage

@param PortalPage layout
@param BrowseRank rank
@param List<BrowseLink> links
@param List<Integer> pageNumbers
@param int currentPage
@param int totalPages
@param long total

@template.portal.layout(page = layout, content = @`
<main role="main" id="main">
<div class="container browse">
	<div class="browse-layout">
		<aside class="browse-sidebar">
			<nav aria-label="Browse by rank">
				<h2 class="browse-sidebar-heading">Browse by</h2>
				<ul class="browse-ranks">
@if(rank == BrowseRank.FAMILY)
					<li><a href="/browse" class="browse-rank is-active" aria-current="page">Families</a></li>
					<li><a href="/browse/genus" class="browse-rank">Genera</a></li>
@else
					<li><a href="/browse" class="browse-rank">Families</a></li>
					<li><a href="/browse/genus" class="browse-rank is-active" aria-current="page">Genera</a></li>
@endif
				</ul>
			</nav>
		</aside>
		<div class="browse-content">
@if(rank == BrowseRank.GENUS)
			<h1>Browse genera</h1>
			<p>Choose a genus to see all its taxa.</p>
@else
			<h1>Browse families</h1>
			<p>Choose a family to see all its taxa.</p>
@endif
@if(links.isEmpty())
@if(rank == BrowseRank.GENUS)
			<p>No genera found.</p>
@else
			<p>No families found.</p>
@endif
@else
@if(rank == BrowseRank.GENUS)
			<p>${total} genera</p>
@else
			<p>${total} families</p>
@endif
			<ul class="browse-links">
			@for(var link : links)
				<li><a href="${link.url()}">${link.name()}</a></li>
			@endfor
			</ul>
@endif
@if(totalPages > 1)
			<nav aria-label="Browse pages" class="browse-pagination">
				<ul class="pagination">
				@if(currentPage > 1)
					<li><a href="${rank.path()}?page=${currentPage - 1}" rel="prev">Previous</a></li>
				@endif
				@for(var number : pageNumbers)
				@if(number == currentPage)
					<li class="active"><span>${number}</span></li>
				@else
					<li><a href="${rank.path()}?page=${number}">${number}</a></li>
				@endif
				@endfor
				@if(currentPage < totalPages)
					<li><a href="${rank.path()}?page=${currentPage + 1}" rel="next">Next</a></li>
				@endif
				</ul>
				<p>Page ${currentPage} of ${totalPages}</p>
			</nav>
@endif
		</div>
	</div>
</div>
</main>
`)
