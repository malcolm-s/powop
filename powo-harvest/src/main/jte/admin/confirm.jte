@import org.powo.harvest.controller.admin.AdminPage

@param AdminPage page
@param String heading
@param String text
@param String action
@param String cancelUrl

@template.admin.layout(page = page, content = @`
<h1>${heading}</h1>
<p>${text}</p>
<form method="post" action="${action}">
	<input type="hidden" name="${page.csrfParameterName()}" value="${page.csrfToken()}">
	<button type="submit" class="danger">Delete</button>
	<a class="button secondary" href="${cancelUrl}">Cancel</a>
</form>
`)
