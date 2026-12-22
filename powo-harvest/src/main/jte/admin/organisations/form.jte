@import java.util.List
@import org.powo.harvest.controller.admin.AdminPage
@import org.powo.harvest.controller.admin.OrganisationForm
@import org.powo.harvest.controller.admin.ResourceRow

@param AdminPage page
@param OrganisationForm form
@param List<ResourceRow> resources
@param List<String> errors
@param boolean editing

@template.admin.layout(page = page, content = @`
<h1>@if(editing)Edit organisation@else New organisation@endif</h1>
@if(!errors.isEmpty())
<ul class="errors">
	@for(var error : errors)
	<li>${error}</li>
	@endfor
</ul>
@endif
<form method="post" action="${page.contextPath() + "/admin/organisations" + (editing ? "/" + form.getIdentifier() : "")}">
	<input type="hidden" name="${page.csrfParameterName()}" value="${page.csrfToken()}">
	<label>Title
		<input type="text" name="title" value="${form.getTitle()}">
	</label>
	<label>Abbreviation
		<input type="text" name="abbreviation" value="${form.getAbbreviation()}">
	</label>
	<label>Description
		<textarea name="description">${form.getDescription()}</textarea>
	</label>
	<label>Bibliographic citation
		<textarea name="bibliographicCitation">${form.getBibliographicCitation()}</textarea>
	</label>
	<label>Subjects
		<input type="text" name="subject" value="${form.getSubject()}">
	</label>
	<div class="form-actions">
		<button type="submit">Save</button>
		<a class="button secondary" href="${page.contextPath()}/admin/organisations">Cancel</a>
		@if(editing)
		<a class="button danger" href="${page.contextPath()}/admin/organisations/${form.getIdentifier()}/delete">Delete</a>
		@endif
	</div>
</form>
@if(editing)
<h2>Resources</h2>
<p><a class="button" href="${page.contextPath()}/admin/resources/new?organisation=${form.getIdentifier()}">Add resource</a></p>
@if(resources.isEmpty())
<p>This organisation has no resources.</p>
@else
<table>
	<thead>
		<tr>
			<th>#</th>
			<th>Title</th>
			<th>URL</th>
			<th>Taxon handling</th>
			<th>Last run</th>
			<th>Actions</th>
		</tr>
	</thead>
	<tbody>
	@for(var row : resources)
		<tr>
			<td>${row.runOrder()}</td>
			<td><a href="${page.contextPath()}/admin/resources/${row.resource().getIdentifier()}">${row.resource().getTitle()}</a></td>
			<td class="url">${row.resource().getUri()}</td>
			<td>${row.taxonModeLabel()}</td>
			<td>${row.lastRunStatus()}</td>
			<td class="actions">
				<a class="button small" href="${page.contextPath()}/admin/resources/${row.resource().getIdentifier()}">Edit</a>
			</td>
		</tr>
	@endfor
	</tbody>
</table>
@endif
@endif
`)
