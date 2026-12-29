@import java.util.Locale
@import org.powo.portal.view.PortalPage
@import org.springframework.context.MessageSource

@param PortalPage layout
@param MessageSource messages
@param Locale locale

@template.portal.layout(page = layout, content = @`
<nav class="static-links" aria-label="About ${messages.getMessage("site.title.abbrev", null, locale)} links">
	<ul>
		<li><a href="about">About ${messages.getMessage("site.title.abbrev", null, locale)}</a></li>
		<li class="active"><a href="what-we-do">What we do</a></li>
		<li><a href="cite-us">Cite Us</a></li>
		<li><a href="contact">Contact</a></li>
	</ul>
</nav>
<main role="main" id="main">
	<div class="container static_text">
		@template.portal.partials.site.site_what_we_do(siteId = layout.siteId())
	</div>
</main>
`)
