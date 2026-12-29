@param String siteId

@if(siteId.equals("colplanta"))
	@template.portal.partials.site.intro_image_colplanta()
@elseif(siteId.equals("colfungi"))
	@template.portal.partials.site.intro_image_colfungi()
@else
	@template.portal.partials.site.intro_image_powo()
@endif
