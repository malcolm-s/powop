@import java.util.Map

@param String siteId
@param Map<String, String> counts

@if(siteId.equals("colplanta"))
<h1 class="sr-only">Colombian Plants made accessible</h1>
<p>
  Browse over <strong>${counts.get("taxon-counts-total")}</strong> scientific names of Colombian plants, including
  <strong>${counts.get("taxon-counts-species")}</strong> accepted species names.
</p>
@elseif(siteId.equals("colfungi"))
<h1 class="sr-only">Colombian Fungi made accessible</h1>
<p>
  Browse over <strong>${counts.get("taxon-counts-total")}</strong> scientific names of Colombian fungi, including
  <strong>${counts.get("taxon-counts-species")}</strong> accepted species names.
</p>
@else
<h1 class="c-intro__title">Welcome to Plants of the World Online</h1>
<p>
  Browse ${counts.get("names")} global plant names, ${counts.get("descriptions")} detailed descriptions, and
  ${counts.get("images")} images
</p>
@endif
