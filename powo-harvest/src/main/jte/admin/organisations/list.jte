@import java.util.List
@import org.powo.harvest.controller.admin.AdminPage
@import org.powo.model.registry.Organisation

@param AdminPage page
@param List<Organisation> organisations

@template.admin.layout(page = page, content = @`
<h1>Organisations</h1>
<p><a class="button" href="${page.contextPath()}/admin/organisations/new">Add organisation</a></p>
@if(organisations.isEmpty())
<p>No organisations yet.</p>
@else
<table>
	<thead>
		<tr>
			<th>Organisation</th>
			<th>Abbreviation</th>
			<th>Description</th>
			<th>Resources</th>
			<th>Actions</th>
		</tr>
	</thead>
	<tbody>
	@for(var organisation : organisations)
		<tr>
			<td><a href="${page.contextPath()}/admin/organisations/${organisation.getIdentifier()}">${organisation.getTitle()}</a></td>
			<td>${organisation.getAbbreviation()}</td>
			<td>${organisation.getDescription() == null ? "" : organisation.getDescription()}</td>
			<td>${organisation.getResources() == null ? 0 : organisation.getResources().size()}</td>
			<td class="actions">
				<a class="button small" href="${page.contextPath()}/admin/organisations/${organisation.getIdentifier()}">Edit</a>
				<a class="button small danger" href="${page.contextPath()}/admin/organisations/${organisation.getIdentifier()}/delete">Delete</a>
			</td>
		</tr>
	@endfor
	</tbody>
</table>
@endif
`)
