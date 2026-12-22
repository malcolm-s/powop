@import java.util.List
@import org.powo.harvest.controller.admin.AdminPage
@import org.powo.harvest.controller.admin.ResourceRow

@param AdminPage page
@param List<ResourceRow> resources

@template.admin.layout(page = page, content = @`
<h1>Resources</h1>
<p><a class="button" href="${page.contextPath()}/admin/resources/new">Add resource</a></p>
@if(resources.isEmpty())
<p>No resources yet.</p>
@else
<table>
	<thead>
		<tr>
			<th>#</th>
			<th>Title</th>
			<th>Organisation</th>
			<th>URL</th>
			<th>Taxon handling</th>
			<th>Skipped content</th>
			<th>Last run</th>
			<th>Actions</th>
		</tr>
	</thead>
	<tbody>
	@for(var row : resources)
		<tr>
			<td>${row.runOrder()}</td>
			<td><a href="${page.contextPath()}/admin/resources/${row.resource().getIdentifier()}">${row.resource().getTitle()}</a></td>
			<td><a href="${page.contextPath()}/admin/organisations/${row.organisationIdentifier()}">${row.organisationTitle()}</a></td>
			<td class="url">${row.resource().getUri()}</td>
			<td>${row.taxonModeLabel()}</td>
			<td>${row.skippedLabel()}</td>
			<td>
				${row.lastRunStatus()}
				@if(row.lastRun() != null)
				<br><small>${row.lastRunStarted()} ${row.lastRunDuration()}</small>
				@endif
			</td>
			<td class="actions">
				<form method="post" action="${page.contextPath()}/admin/resources/${row.resource().getIdentifier()}/run">
					<input type="hidden" name="${page.csrfParameterName()}" value="${page.csrfToken()}">
					@if(page.running())
					<button type="submit" disabled>Run</button>
					@else
					<button type="submit">Run</button>
					@endif
				</form>
				<a class="button small" href="${page.contextPath()}/admin/resources/${row.resource().getIdentifier()}">Edit</a>
				<a class="button small danger" href="${page.contextPath()}/admin/resources/${row.resource().getIdentifier()}/delete">Delete</a>
			</td>
		</tr>
	@endfor
	</tbody>
</table>
@endif
`)
