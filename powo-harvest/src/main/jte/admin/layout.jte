@import gg.jte.Content
@import org.powo.harvest.controller.admin.AdminPage

@param AdminPage page
@param Content content

<!DOCTYPE html>
<html lang="en">
<head>
	<meta charset="utf-8">
	<meta name="viewport" content="width=device-width, initial-scale=1">
	<title>${page.title()} - POWO Harvester</title>
	<link rel="stylesheet" href="${page.contextPath()}/admin/assets/admin.css">
</head>
<body>
<header>
	<div class="brand">POWO Harvester</div>
	<nav>
		<a href="${page.contextPath()}/admin/resources" class="${"resources".equals(page.active()) ? "active" : ""}">Resources</a>
		<a href="${page.contextPath()}/admin/organisations" class="${"organisations".equals(page.active()) ? "active" : ""}">Organisations</a>
		<a href="${page.contextPath()}/admin/runs" class="${"runs".equals(page.active()) ? "active" : ""}">Runs</a>
		<a href="${page.contextPath()}/admin/config" class="${"config".equals(page.active()) ? "active" : ""}">Config</a>
	</nav>
</header>
<main>
@if(!page.message().isEmpty())
	<div class="message">${page.message()}</div>
@endif
@if(!page.error().isEmpty())
	<div class="error">${page.error()}</div>
@endif
@if(page.running())
	<div class="warning">A harvest is running.</div>
@endif
${content}
</main>
</body>
</html>
