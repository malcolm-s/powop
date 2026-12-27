@import gg.jte.Content
@import org.powo.portal.view.PortalPage

@param PortalPage page
@param Content content

<!doctype html>
<html class="no-js" lang="en">
<head>
	$unsafe{page.assets().headScripts()}
	<title>${page.title()}</title>
	<meta http-equiv="X-UA-Compatible" content="IE=edge" />
	<meta name="viewport" content="initial-scale=1.0">
@if(page.favicon() != null)
	<link rel="icon" type="image/x-icon" href="/img/${page.favicon()}">
@endif
	<meta property="og:site_name" content="${page.siteTitle()}" />
	<meta property="og:type" content="website" />
	<meta property="og:title" content="${page.title()}" />
	<meta name="twitter:title" content="${page.title()}" />
	<link href="https://fonts.googleapis.com/css?family=Roboto:300,400,500,700" rel="stylesheet" type="text/css">
	<link href="/${page.assets().stylesheetUrl()}" rel="stylesheet">
</head>
<body>
$unsafe{page.assets().bodyScript()}
<a class="skip-main" href="#main">Skip to main content</a>
<div class="s-page s-page--home s-theme-home s-${page.siteId()}">
	<div class="s-page-wrapper">
		<header class="c-header">
			<div class="container">
				<a id="kew-logo" href="/" aria-label="${page.siteTitle()}-Go to the homepage">$unsafe{page.assets().logoSvg()}</a>
				<nav class="top-right-nav" aria-label="Site links">
					<button class="toggle-nav" aria-expanded="false">
						<svg xmlns="http://www.w3.org/2000/svg" width="0" height="0" class="hide-svg" role="img">
							<g id="burgericon">
								<path fill="#262626" fill-rule="evenodd" d="M21 18a1 1 0 0 1 0 2H3a1 1 0 0 1 0-2h18zm0-7a1 1 0 0 1 0 2H3a1 1 0 0 1 0-2h18zm0-7a1 1 0 0 1 0 2H3a1 1 0 1 1 0-2h18z"></path>
							</g>
						</svg>
						<svg xmlns="http://www.w3.org/2000/svg" width="0" height="0" class="hide-svg">
							<g id="closeicon">
								<path fill-rule="evenodd" d="M4.243 2.707l7.716 7.717 7.719-7.717a1 1 0 0 1 1.32-.083l.094.083a1 1 0 0 1 0 1.414l-7.718 7.717 7.84 7.84a1 1 0 0 1-1.415 1.414l-7.839-7.839-7.839 7.839a1 1 0 0 1-1.32.083l-.094-.083a1 1 0 0 1 0-1.414l7.838-7.84-7.717-7.717a1 1 0 1 1 1.415-1.414z"></path>
							</g>
						</svg>
						<svg aria-label="Open navigation" class="icon" width="24" height="24" viewBox="0 0 24 24"><use id="target" xlink:href="#burgericon"></use></svg>
					</button>
					<ul tabindex="-1">
						<li><a class="top-link" href="/">Home</a></li>
						<li><a class="top-link" href="/browse">Browse</a></li>
						<li class="desktop"><a class="top-link" href="/about">About</a></li>
						<li class="mobile">
							<a class="top-link about-toggle" href="#" role="button">About</a>
							<ul class="children">
								<li><button class="top-link about-toggle">Back</button></li>
								<li><a class="top-link" href="/about">About</a></li>
								<li><a class="top-link" href="/what-we-do">What we do</a></li>
								<li><a class="top-link" href="/cite-us">Cite Us</a></li>
								<li><a class="top-link" href="/contact">Contact</a></li>
							</ul>
						</li>
						<li><a class="top-link last" href="/search-help">Help</a></li>
					</ul>
				</nav>
				<form id="search_box" class="form-inline--search input-group" role="search">
					<label for="refine" class="sr-only">Search</label>
					<input id="refine" type="search" class="form-control refine" placeholder="Search by keyword">
					<div class="input-group-btn">
						<button type="button" class="btn btn-default" id="search-button" name="search" aria-label="search">
							<span class="glyphicon glyphicon-search"></span>
						</button>
					</div>
				</form>
			</div>
		</header>
		<main role="main" id="main">
			${content}
		</main>
		<footer class="site-footer">
			<div class="footer-layer-one">
				<nav aria-label="Footer links">
					<ul>
						<li><a class="footer-link" href="https://www.kew.org/terms-and-conditions">Terms and conditions</a></li>
						<li><a class="footer-link" href="https://www.kew.org/about-us/reports-and-policies/privacy">Privacy</a></li>
						<li><a class="footer-link" href="https://www.kew.org/about-us/reports-and-policies/cookies">Cookies</a></li>
						<li><a class="footer-link" href="https://www.kew.org/about-us/reports-and-policies/website-accessibility">Accessibility</a></li>
						<li><a class="footer-link" href="https://www.kew.org/about-us/reports-and-policies/anti-slavery-policy">Modern slavery</a></li>
					</ul>
				</nav>
				<small>&copy; Board of Trustees of the Royal Botanic Gardens, Kew</small>
			</div>
			<div class="footer-layer-two"><a class="footer-link" href="https://www.kew.org">Visit kew.org</a></div>
		</footer>
	</div>
</div>
<script src="/${page.assets().scriptUrl()}"></script>
<script>
	require(['jquery', 'static'], function($, component) {
		$(document).ready(function() {
			component.initialize();
		});
	});
</script>
</body>
</html>
