@import org.powo.portal.view.PortalPage

@param PortalPage layout
@param String message

@template.portal.layout(page = layout, content = @`
<section>
	<div class="container error-msg static_text">
		<h1>${message}</h1>
		<a href="/">Back to Homepage</a>
	</div>
</section>
`)
