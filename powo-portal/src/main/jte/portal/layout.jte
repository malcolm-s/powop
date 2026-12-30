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
@if(page.ogUrl() != null)
	<meta property="og:url" content="${page.ogUrl()}" />
	<meta name="twitter:url" content="${page.ogUrl()}" />
@endif
	<meta property="og:title" content="${page.title()}" />
@if(page.description() != null)
	<meta property="og:description" content="${page.description()}" />
	<meta name="twitter:description" content="${page.description()}" />
@endif
@if(page.ogImage() != null)
	<meta property="og:image" content="${page.ogImage()}" />
@endif
	<meta name="twitter:title" content="${page.title()}" />
	<link href="https://fonts.googleapis.com/css?family=Roboto:300,400,500,700" rel="stylesheet" type="text/css">
	<link href="/${page.assets().stylesheetUrl()}" rel="stylesheet">
</head>
<body class="${page.bodyClass()}">
$unsafe{page.assets().bodyScript()}
<a class="skip-main" href="#main">Skip to main content</a>
<div id="svgs" style="display:none">
	@template.portal.partials.svg.leaf()
	@template.portal.partials.svg.mushroom()
	@template.portal.partials.svg.chevron()
	@if("colplanta".equals(page.siteId()))
		@template.portal.partials.svg.colplanta()
	@elseif("colfungi".equals(page.siteId()))
		@template.portal.partials.svg.colfungi()
	@else
		@template.portal.partials.svg.powo()
	@endif
</div>
<div id="${page.wrapperId()}" class="s-page ${page.pageClass()} s-${page.siteId()}">
	<div class="s-page-wrapper">
		@template.portal.partials.page_header(page = page)
		${content}
		@template.portal.partials.footer_links()
	</div>
</div>
<script src="/${page.assets().searchScriptUrl()}" defer></script>
<script src="/${page.assets().scriptUrl()}"></script>
@if(page.initialize() != null)
<script>
	require(['jquery', '${page.initialize()}'], function($, component) {
		$(document).ready(function() {
			component.initialize();
		});
	});
</script>
@endif
</body>
</html>
