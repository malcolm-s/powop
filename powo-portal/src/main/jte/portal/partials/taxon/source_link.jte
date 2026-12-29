@import org.powo.model.registry.Organisation

@param Organisation source
@param boolean bracketed

<a href="#source-${source.getAbbreviation()}" title="${source.getTitle()}" aria-label="${source.getTitle()}">@if(bracketed)[${source.getAbbreviation()}]@else${source.getAbbreviation()}@endif</a>
