@import java.util.List
@import org.powo.portal.view.FamilyLink
@import org.powo.portal.view.PortalPage

@param PortalPage layout
@param List<FamilyLink> families
@param List<Integer> pageNumbers
@param int currentPage
@param int totalPages
@param long totalFamilies

@template.portal.layout(page = layout, content = @`
<div class="container browse">
	<h1>Browse families</h1>
	<p>Choose a family to see all its taxa.</p>
@if(families.isEmpty())
	<p>No families found.</p>
@else
	<p>${totalFamilies} families</p>
	<ul class="browse-families">
	@for(var family : families)
		<li><a href="${family.url()}">${family.name()}</a></li>
	@endfor
	</ul>
@endif
@if(totalPages > 1)
	<nav aria-label="Browse pages" class="browse-pagination">
		<ul class="pagination">
		@if(currentPage > 1)
			<li><a href="/browse?page=${currentPage - 1}" rel="prev">Previous</a></li>
		@endif
		@for(var number : pageNumbers)
		@if(number == currentPage)
			<li class="active"><span>${number}</span></li>
		@else
			<li><a href="/browse?page=${number}">${number}</a></li>
		@endif
		@endfor
		@if(currentPage < totalPages)
			<li><a href="/browse?page=${currentPage + 1}" rel="next">Next</a></li>
		@endif
		</ul>
		<p>Page ${currentPage} of ${totalPages}</p>
	</nav>
@endif
</div>
`)
