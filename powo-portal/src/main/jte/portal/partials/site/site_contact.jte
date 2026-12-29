@param String siteId

@if(siteId.equals("colplanta"))
	@template.portal.partials.site.contact_colplanta()
@elseif(siteId.equals("colfungi"))
	@template.portal.partials.site.contact_colfungi()
@else
	@template.portal.partials.site.contact_powo()
@endif
