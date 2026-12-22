@import java.util.List
@import org.powo.harvest.controller.admin.AdminPage
@import org.powo.harvest.controller.admin.RunRow

@param AdminPage page
@param List<RunRow> runs

@template.admin.layout(page = page, content = @`
<h1>Runs</h1>
<div class="toolbar">
	<form method="post" action="${page.contextPath()}/admin/runs/run-all">
		<input type="hidden" name="${page.csrfParameterName()}" value="${page.csrfToken()}">
		@if(page.running())
		<button type="submit" disabled>Harvest all</button>
		@else
		<button type="submit">Harvest all</button>
		@endif
	</form>
	<form method="post" action="${page.contextPath()}/admin/runs/reindex">
		<input type="hidden" name="${page.csrfParameterName()}" value="${page.csrfToken()}">
		@if(page.running())
		<button type="submit" disabled>Reindex taxa</button>
		@else
		<button type="submit">Reindex taxa</button>
		@endif
	</form>
	<a class="button secondary" href="${page.contextPath()}/admin/runs">Refresh</a>
</div>
@if(runs.isEmpty())
<p>No runs yet.</p>
@else
<table>
	<thead>
		<tr>
			<th>Job</th>
			<th>Resource</th>
			<th>Status</th>
			<th>Started</th>
			<th>Duration</th>
			<th>Exit code</th>
		</tr>
	</thead>
	<tbody>
	@for(var row : runs)
		<tr class="${row.failed() ? "failed" : (row.completed() ? "completed" : "")}">
			<td>${row.job()}</td>
			<td>${row.resource()}</td>
			<td>${row.status()}</td>
			<td>${row.started()}</td>
			<td>${row.duration()}</td>
			<td title="${row.exitDescription()}">${row.exitCode()}</td>
		</tr>
	@endfor
	</tbody>
</table>
@endif
`)
