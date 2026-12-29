@import org.powo.portal.view.Bibliography

@param Bibliography bibliography

<div id="bibliography-citations">
@if(bibliography.getAccepted() != null && !bibliography.getAccepted().isEmpty())
	<h3>Accepted by</h3>
	<ul>
	@for(var reference : bibliography.getAccepted())
		<li id="${reference.getIdentifier()}" class="offset bibliographic-citation">$unsafe{reference.getBibliographicCitation()}</li>
	@endfor
	</ul>
@endif
@if(bibliography.getNotAccepted() != null && !bibliography.getNotAccepted().isEmpty())
	<h3>Not accepted by</h3>
	<ul>
	@for(var reference : bibliography.getNotAccepted())
		<li id="${reference.getIdentifier()}" class="offset bibliographic-citation">$unsafe{reference.getBibliographicCitation()}@if(reference.getTaxonRemarks() != null) [${reference.getTaxonRemarks()}]@endif</li>
	@endfor
	</ul>
@endif
@if(bibliography.getLiturature() != null && !bibliography.getLiturature().isEmpty())
	<h3>Literature</h3>
	@for(var entry : bibliography.getLiturature().entrySet())
	<h4>${entry.getKey()}</h4>
	<ul>
		@for(var reference : entry.getValue())
		<li id="${reference.getIdentifier()}" class="offset bibliographic-citation">$unsafe{reference.getBibliographicCitation()}</li>
		@endfor
	</ul>
	@endfor
@endif
</div>
