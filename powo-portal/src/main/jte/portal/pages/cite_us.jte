@import java.util.Locale
@import org.powo.portal.view.PortalPage
@import org.springframework.context.MessageSource

@param PortalPage layout
@param MessageSource messages
@param Locale locale
@param String citationYear
@param String citationDate

@template.portal.layout(page = layout, content = @`
<nav class="static-links" aria-label="About ${messages.getMessage("site.title.abbrev", null, locale)} links">
	<ul>
		<li><a href="about">About ${messages.getMessage("site.title.abbrev", null, locale)}</a></li>
		<li><a href="what-we-do">What we do</a></li>
		<li class="active"><a href="cite-us">Cite Us</a></li>
		<li><a href="contact">Contact</a></li>
	</ul>
</nav>
<main role="main" id="main">
	<div class="container static_text">
		@template.portal.partials.site.site_cite(siteId = layout.siteId(), citationYear = citationYear, citationDate = citationDate)
	</div>
</main>
`)
