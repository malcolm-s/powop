@import org.powo.portal.view.PortalPage
@import org.powo.portal.view.ResultsPage
@import org.powo.portal.view.helpers.NameHelper

@param PortalPage layout
@param ResultsPage results
@param NameHelper names

@template.portal.layout(page = layout, content = @`
<div class="main-content results-grid">
	<div class="results__cross-site-help container">
		@template.portal.partials.site.site_cross_help(siteId = layout.siteId())
	</div>
	@template.portal.partials.results.results_container(results = results, names = names)
</div>
<script>
	window.siteData = {
		basePageTitle: "${layout.title()}"
	}
</script>
`)
