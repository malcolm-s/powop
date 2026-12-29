@param String siteId

@if(siteId.equals("colplanta"))
<div class="cross-site-help">
  Looking for a Colombian fungi instead? <a class="cross-site-help__link" href="https://colfungi.org">Visit ColFungi @template.portal.partials.svg.external_link()</a>
</div>
@elseif(siteId.equals("colfungi"))
<div class="cross-site-help">
  Looking for a Colombian plant instead? <a class="cross-site-help__link" href="http://colplanta.org">Visit ColPlantA @template.portal.partials.svg.external_link()</a>
</div>
@endif
