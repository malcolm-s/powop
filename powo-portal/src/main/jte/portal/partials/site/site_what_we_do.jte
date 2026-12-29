@param String siteId

@if(siteId.equals("colplanta"))
	@template.portal.partials.site.what_we_do_colplanta()
@elseif(siteId.equals("colfungi"))
	@template.portal.partials.site.what_we_do_colfungi()
@else
	@template.portal.partials.site.what_we_do_powo()
@endif
