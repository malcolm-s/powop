@param String siteId

@if(siteId.equals("colplanta"))
	@template.portal.partials.site.about_colplanta()
@elseif(siteId.equals("colfungi"))
	@template.portal.partials.site.about_colfungi()
@else
	@template.portal.partials.site.about_powo()
@endif
