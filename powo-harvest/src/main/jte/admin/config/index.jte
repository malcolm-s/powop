@import org.powo.harvest.controller.admin.AdminPage

@param AdminPage page
@param String username

@template.admin.layout(page = page, content = @`
<h1>Configuration</h1>
<p>Signed in as <strong>${username}</strong>.</p>

<h2>Export</h2>
<p>Download organisations and resources as JSON.</p>
<p><a class="button" href="${page.contextPath()}/api/1/data">Export configuration</a></p>

<h2>Import</h2>
<p>Load a configuration into an empty database.</p>
<form method="post" enctype="multipart/form-data" action="${page.contextPath()}/admin/config/import?${page.csrfParameterName()}=${page.csrfToken()}">
	<input type="hidden" name="${page.csrfParameterName()}" value="${page.csrfToken()}">
	<input type="file" name="file" accept="application/json">
	<button type="submit">Import configuration</button>
</form>

<h2>Session</h2>
<form method="post" action="${page.contextPath()}/admin/logout">
	<input type="hidden" name="${page.csrfParameterName()}" value="${page.csrfToken()}">
	<button type="submit">Log out</button>
</form>
`)
