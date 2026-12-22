@import java.util.List
@import org.powo.harvest.controller.admin.AdminPage
@import org.powo.harvest.controller.admin.ResourceForm
@import org.powo.model.constants.ContentType
@import org.powo.model.constants.TaxonMode
@import org.powo.model.registry.Organisation

@param AdminPage page
@param ResourceForm form
@param List<Organisation> organisations
@param List<String> errors
@param boolean editing

@template.admin.layout(page = page, content = @`
<h1>@if(editing)Edit resource@else New resource@endif</h1>
@if(!errors.isEmpty())
<ul class="errors">
	@for(var error : errors)
	<li>${error}</li>
	@endfor
</ul>
@endif
<form method="post" action="${page.contextPath() + "/admin/resources" + (editing ? "/" + form.getIdentifier() : "")}">
	<input type="hidden" name="${page.csrfParameterName()}" value="${page.csrfToken()}">
	@if(editing)
	<p><strong>Identifier:</strong> ${form.getIdentifier()}</p>
	@endif
	<label>Title
		<input type="text" name="title" value="${form.getTitle()}">
	</label>
	<label>Organisation
		<select name="organisation">
			<option value="">Choose organisation</option>
			@for(var organisation : organisations)
			@if(form.getOrganisation() != null && form.getOrganisation().equals(organisation.getIdentifier()))
			<option value="${organisation.getIdentifier()}" selected>${organisation.getTitle()}</option>
			@else
			<option value="${organisation.getIdentifier()}">${organisation.getTitle()}</option>
			@endif
			@endfor
		</select>
	</label>
	<label>URL
		<input type="text" name="uri" value="${form.getUri()}">
	</label>
	<label>Image prefix
		<input type="text" name="imagePrefix" value="${form.getImagePrefix()}">
	</label>
	<label>Taxon handling
		<select name="taxonMode">
			@for(var mode : TaxonMode.values())
			@if(form.getTaxonMode() == mode)
			<option value="${mode.name()}" selected>@if(mode == TaxonMode.NAMES)Import names@elseif(mode == TaxonMode.TAXONOMY)Import taxonomy@else Content only@endif</option>
			@else
			<option value="${mode.name()}">@if(mode == TaxonMode.NAMES)Import names@elseif(mode == TaxonMode.TAXONOMY)Import taxonomy@else Content only@endif</option>
			@endif
			@endfor
		</select>
	</label>
	<fieldset>
		<legend>Skipped content</legend>
		@for(var type : ContentType.values())
		<label class="checkbox">
			@if(form.getSkippedContentTypes() != null && form.getSkippedContentTypes().contains(type))
			<input type="checkbox" name="skippedContentTypes" value="${type.name()}" checked>
			@else
			<input type="checkbox" name="skippedContentTypes" value="${type.name()}">
			@endif
			${type.name()}
		</label>
		@endfor
	</fieldset>
	<div class="form-actions">
		<button type="submit">Save</button>
		<a class="button secondary" href="${page.contextPath()}/admin/resources">Cancel</a>
		@if(editing)
		<a class="button danger" href="${page.contextPath()}/admin/resources/${form.getIdentifier()}/delete">Delete</a>
		@endif
	</div>
</form>
`)
