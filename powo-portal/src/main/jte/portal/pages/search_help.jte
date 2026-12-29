@import org.powo.portal.view.PortalPage

@param PortalPage layout

@template.portal.layout(page = layout, content = @`
<main role="main" id="main">
	<div class="container static_text">
		@template.portal.partials.site.site_help(siteId = layout.siteId())
	</div>
</main>
`)
