@import org.powo.portal.view.PortalPage

@param PortalPage page

<header class="c-header">
	<div class="container">
		<a id="kew-logo" href="/" aria-label="${page.siteTitle()}-Go to the homepage">$unsafe{page.assets().logoSvg()}</a>
		<nav class="top-right-nav" aria-label="Site links">
			<button class="toggle-nav" aria-expanded="false">
				@template.portal.partials.svg.navigation_icons()
			</button>
			<ul tabindex="-1">
				<li><a class="top-link" href="/">Home</a></li>
				<li><a class="top-link" href="/browse">Browse</a></li>
				<li class="desktop"><a class="top-link" href="/about">About</a></li>
				<li class="mobile">
					<a class="top-link about-toggle" href="#" role="button">About @template.portal.partials.svg.more()</a>
					<ul class="children">
						<li><button class="top-link about-toggle">@template.portal.partials.svg.back() Back</button></li>
						<li><a class="top-link" href="/about">About</a></li>
						<li><a class="top-link" href="/what-we-do">What we do</a></li>
						<li><a class="top-link" href="/cite-us">Cite Us</a></li>
						<li><a class="top-link" href="/contact">Contact</a></li>
					</ul>
				</li>
				<li><a class="top-link last" href="/search-help">Help</a></li>
			</ul>
		</nav>
		@if(page.withSearchBox())
			@template.portal.partials.search_box(search = page.search(), showAdvanced = page.showAdvancedSearch())
		@endif
	</div>
</header>
