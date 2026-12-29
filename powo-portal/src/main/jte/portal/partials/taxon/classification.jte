@import org.apache.commons.text.WordUtils
@import org.powo.model.Taxon
@import org.powo.portal.view.helpers.NameHelper

@param Taxon taxon
@param NameHelper names

<dl class="taxon-classification">
@for(var i = 0; i < taxon.getHigherClassification().size(); i++)
	@if(i < taxon.getHigherClassification().size() - 1)
		<div class="taxon-classification__item">
			<dt>@if(taxon.getHigherClassification().get(i).getTaxonRank() != null)${WordUtils.capitalizeFully(taxon.getHigherClassification().get(i).getTaxonRank().toString())}@endif: </dt>
			<dd>$unsafe{names.taxonLinkHtml(taxon.getHigherClassification().get(i))}</dd>
		</div>
	@endif
@endfor
</dl>
