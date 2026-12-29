@param String siteId

@if(siteId.equals("colplanta"))
	@template.portal.partials.site.help_colplanta()
@elseif(siteId.equals("colfungi"))
	@template.portal.partials.site.help_colfungi()
@else
	@template.portal.partials.site.help_powo()
@endif
