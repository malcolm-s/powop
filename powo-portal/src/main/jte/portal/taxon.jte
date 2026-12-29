@import java.util.List
@import java.util.Locale
@import org.powo.model.Taxon
@import org.powo.portal.view.Bibliography
@import org.powo.portal.view.Descriptions
@import org.powo.portal.view.Descriptions.DescriptionsBySource
@import org.powo.portal.view.Distributions
@import org.powo.portal.view.IdentificationView
@import org.powo.portal.view.PortalPage
@import org.powo.portal.view.ScientificNames
@import org.powo.portal.view.Sources
@import org.powo.portal.view.TaxonImageSet
@import org.powo.portal.view.VernacularNames
@import org.powo.portal.view.helpers.NameHelper
@import org.springframework.context.MessageSource

@param PortalPage layout
@param Taxon taxon
@param NameHelper names
@param MessageSource messages
@param Locale locale
@param String summary
@param Sources sources
@param Descriptions descriptions
@param Descriptions uses
@param TaxonImageSet imageSet
@param Distributions distributions
@param ScientificNames children
@param ScientificNames synonyms
@param VernacularNames vernacularNames
@param Bibliography bibliography
@param List<IdentificationView> identifications
@param int identificationsCount

@template.portal.layout(page = layout, content = @`
<main role="main" class="c-article" id="main">
	<div class="c-article-header">
		<div class="container">
			<div class="c-summary">
				@template.portal.partials.taxon.classification(taxon = taxon, names = names)
				<h1 class="c-summary__heading">$unsafe{names.taxonNameAndAuthorMarkup(taxon)}</h1>
				<div class="details">
					$unsafe{summary}
					@if(taxon.getAcceptedNameUsage() != null)
						$unsafe{names.taxonLinkHtml(taxon.getAcceptedNameUsage())}
					@endif
				</div>
			</div>
			@if(imageSet != null && imageSet.getHeaderImage() != null)
				<a href="#" class="c-gallery-header" role="button" aria-label="Open image gallery">
					<img src="${imageSet.getHeaderImage().getFullsizeUrl()}" alt="" />
				</a>
			@endif
		</div>
	</div>

	<nav class="navbar navbar-default navbar--article navbar-expand-lg" aria-label="Internal page navigation">
		<button class="navbar-toggler mobile-menu" data-toggle="collapse" data-target="#navbarSupportedContent" aria-controls="navbarSupportedContent" aria-expanded="false" aria-label="Internal page navigation">
			On this page
			<svg class="pull-right" width="14" height="8" viewBox="0 0 14 8" xmlns="http://www.w3.org/2000/svg">
				<path d="M0 1.044C0 .776.103.51.308.305a1.058 1.058 0 0 1 1.487 0L7 5.478 12.205.305a1.058 1.058 0 0 1 1.487 0c.41.408.41 1.07 0 1.477L7.744 7.694a1.056 1.056 0 0 1-1.487 0L.308 1.782A1.035 1.035 0 0 1 0 1.044Z" fill="#262626" fill-rule="evenodd"/>
			</svg>
		</button>
		<div class="c-article-nav collapse navbar-collapse" id="navbarSupportedContent">
			<ul class="nav navbar-nav navbar-nav--article nav-item">
				@if(descriptions != null)
					<li><a href="#descriptions">Descriptions</a></li>
				@endif
				@if(uses != null)
					<li><a href="#uses">Uses</a></li>
				@endif
				@if(imageSet != null)
					<li><a href="#image-gallery">Images</a></li>
				@endif
				@if(distributions != null)
					<li><a href="#distribution-map">Distribution</a></li>
				@endif
				@if(children != null)
					<li><a href="#children">Accepted ${names.childRankText(taxon)}</a></li>
				@endif
				@if(synonyms != null)
					<li><a href="#synonyms">Synonyms</a></li>
				@endif
				@if(vernacularNames != null)
					<li><a href="#vernacular-names">Common Names</a></li>
				@endif
				<li><a href="#other-data">Other Data</a></li>
				@if(bibliography != null)
					<li><a href="#bibliography">Bibliography</a></li>
				@endif
				<li><a href="#sources">Sources</a></li>
			</ul>
			<button aria-label="Back to top of page" class="glyphicon glyphicon-arrow-up to-top"></button>
		</div>
	</nav>

	<div class="container">
	@if(descriptions != null)
		<section id="descriptions" class="c-article-section">
			<h2>
				<button class="btn btn-default collapser c-article-section__title"
					data-toggle="collapse"
					data-target="#descriptions-main"
					aria-expanded="true">
					Descriptions
				</button>
			</h2>
			<div id="descriptions-main" class="container collapse in">
				<div class="row">
					<aside class="c-article-section__aside">
						@if(!descriptions.getSynonymsIncluded().isEmpty())
							<p class="includes_data"><b>Includes data from the synonyms: </b></p>
							<ul class="c-plain-list includes_data">
							@for(var synonym : descriptions.getSynonymsIncluded())
								<li>$unsafe{names.taxonLinkHtml(synonym)}</li>
							@endfor
							</ul>
						@endif
					</aside>
					<div class="c-article-section__content">
					@for(var sourceIndex = 0; sourceIndex < descriptions.getBySource().size(); sourceIndex++)
						<div class="description">
							<h3>
								<button class="btn btn-default collapser ${sourceIndex > 0 ? "collapsed" : ""}"
									data-toggle="collapse"
									data-target="#descriptions-${descriptions.getBySource().get(sourceIndex).source.getAbbreviation()}-${sourceIndex}"
									aria-expanded="${sourceIndex == 0 ? "true" : "false"}">
									According to ${descriptions.getBySource().get(sourceIndex).source.getTitle()}@if(descriptions.getBySource().get(sourceIndex).isFromSynonym) under the synonym ${descriptions.getBySource().get(sourceIndex).asTaxon.getScientificName()}@endif
								</button>
							</h3>
							<small>@template.portal.partials.taxon.source_link(source = descriptions.getBySource().get(sourceIndex).source, bracketed = true)</small>
							<div id="descriptions-${descriptions.getBySource().get(sourceIndex).source.getAbbreviation()}-${sourceIndex}" class="collapse ${sourceIndex == 0 ? " in" : ""}">
								@if(descriptions.getBySource().get(sourceIndex).conceptSource != null)
									<p class="descriptions-concept-source">${descriptions.getBySource().get(sourceIndex).conceptSource}</p>
								@endif
								<dl class="c-article-desc-table">
								@for(var byType : descriptions.getBySource().get(sourceIndex).byType)
									<dt>
									@for(var type : byType.type.getTypeHierarchy())
										<span class="description-type-list-item">${messages.getMessage(type.name(), null, locale)}</span>
									@endfor
									</dt>
									<dd>
									@for(var description : byType.descriptions)
										$unsafe{description.getDescription()}
									@endfor
									</dd>
								@endfor
								</dl>
							</div>
						</div>
					@endfor
					</div>
				</div>
			</div>
		</section>
	@endif

	@if(uses != null)
		<section id="uses" class="c-article-section">
			<h2>
				<button class="btn btn-default collapser c-article-section__title"
					data-toggle="collapse"
					data-target="#uses-main"
					aria-expanded="true">
					Uses
				</button>
			</h2>
			<div id="uses-main" class="container collapse in">
				<div class="row">
					<aside class="c-article-section__aside">
						@if(!uses.getSynonymsIncluded().isEmpty())
							<p class="includes_data"><b>Includes data from the synonyms: </b></p>
							<ul class="c-plain-list includes_data">
							@for(var synonym : uses.getSynonymsIncluded())
								<li>$unsafe{names.taxonLinkHtml(synonym)}</li>
							@endfor
							</ul>
						@endif
					</aside>
					<div class="c-article-section__content">
					@for(var sourceIndex = 0; sourceIndex < uses.getBySource().size(); sourceIndex++)
						<div class="description">
							<h3>
								<button class="btn btn-default collapser ${sourceIndex > 0 ? "collapsed" : ""}"
									data-toggle="collapse"
									data-target="#uses-${uses.getBySource().get(sourceIndex).source.getAbbreviation()}-${sourceIndex}"
									aria-expanded="${sourceIndex == 0 ? "true" : "false"}">
									According to ${uses.getBySource().get(sourceIndex).source.getTitle()}@if(uses.getBySource().get(sourceIndex).isFromSynonym) under the synonym ${uses.getBySource().get(sourceIndex).asTaxon.getScientificName()}@endif
								</button>
							</h3><small>@template.portal.partials.taxon.source_link(source = uses.getBySource().get(sourceIndex).source, bracketed = true)</small>
							<dl id="uses-${uses.getBySource().get(sourceIndex).source.getAbbreviation()}-${sourceIndex}" class="collapse ${sourceIndex == 0 ? " in" : ""}">
							@for(var byType : uses.getBySource().get(sourceIndex).byType)
								<dt>
								@for(var type : byType.type.getTypeHierarchy())
									<span class="description-type-list-item">${messages.getMessage(type.name(), null, locale)}</span>
								@endfor
								</dt>
								<dd>
								@for(var description : byType.descriptions)
									$unsafe{description.getDescription()}
								@endfor
								</dd>
							@endfor
							</dl>
						</div>
					@endfor
					</div>
				</div>
			</div>
		</section>
	@endif

	@if(imageSet != null)
		<section id="image-gallery" class="c-article-section">
			<h2>
				<button class="btn btn-default collapser c-article-section__title"
					data-toggle="collapse"
					data-target="#gallery-main"
					aria-expanded="true">
					Images
				</button>
			</h2>
			<div id="gallery-main" class="container collapse in">
				<div class="row">
					<aside class="c-article-section__aside">
						<p>Includes ${imageSet.imageCount()} images</p>
						<p class="sr-only">Please check description above for more details.</p>
						<ul class="c-reference-list">
							<li><span class="glyphicon glyphicon-book" aria-hidden="true"></span></li>
							@for(var source : imageSet.getSources())
							<li>@template.portal.partials.taxon.source_link(source = source, bracketed = false)</li>
							@endfor
						</ul>
					</aside>
					<div class="c-article-section__content">
						<div class="c-gallery clearfix">
						@for(var image : imageSet.getImages())
							<div class="c-gallery__image-container">
								<a href="${image.getFullsizeUrl()}" role="button" data-caption="${image.getCaption() != null ? image.getCaption() : ""}" aria-expanded="false" aria-label="Open image gallery">
									<img src="${image.getThumbnailUrl()}" alt="">
								</a>
							</div>
						@endfor
						</div>
					</div>
				</div>
			</div>
		</section>
	@endif

	@if(distributions != null)
		<section id="distribution-map" class="c-article-section">
			<h2>
				<button class="btn btn-default collapser c-article-section__title"
					data-toggle="collapse"
					data-target="#distribution-main"
					aria-expanded="true">
					Distribution
				</button>
			</h2>
			<div id="distribution-main" class="container collapse in">
				<div class="row">
					<aside class="c-article-section__aside">
						<ul class="c-reference-list">
							<li><span class="glyphicon glyphicon-book" aria-hidden="true"></span></li>
							@for(var source : distributions.getSources())
							<li>@template.portal.partials.taxon.source_link(source = source, bracketed = false)</li>
							@endfor
						</ul>
					</aside>
					<div class="c-article-section__content">
						<div id="c-map">
						</div>

						<button class="btn btn-default collapser"
							data-toggle="collapse"
							data-target="#distribution-listing"
							aria-expanded="true">
							Full Distribution Listing
						</button>
						<div id="distribution-listing" class="collapse in">
						@if(!distributions.getDoubtful().isEmpty())
							<h3>Doubtfully present in:</h3>
							<p>
							@for(var i = 0; i < distributions.getDoubtful().size(); i++)
								${distributions.getDoubtful().get(i).getLocality()}@if(i < distributions.getDoubtful().size() - 1), @endif
							@endfor
							</p>
						@endif
						@if(!distributions.getNatives().isEmpty())
							<h3>Native to:</h3>
							<p>
							@for(var i = 0; i < distributions.getNatives().size(); i++)
								${distributions.getNatives().get(i).getLocality()}@if(i < distributions.getNatives().size() - 1), @endif
							@endfor
							</p>
						@endif
						@if(!distributions.getPresent().isEmpty())
							<h3>Present in:</h3>
							<p>
							@for(var i = 0; i < distributions.getPresent().size(); i++)
								${distributions.getPresent().get(i).getLocality()}@if(i < distributions.getPresent().size() - 1), @endif
							@endfor
							</p>
						@endif
						@if(!distributions.getExtinct().isEmpty())
							<h3>Extinct in:</h3>
							<p>
							@for(var i = 0; i < distributions.getExtinct().size(); i++)
								${distributions.getExtinct().get(i).getLocality()}@if(i < distributions.getExtinct().size() - 1), @endif
							@endfor
							</p>
						@endif
						@if(!distributions.getIntroduced().isEmpty())
							<h3>Introduced into:</h3>
							<p>
							@for(var i = 0; i < distributions.getIntroduced().size(); i++)
								${distributions.getIntroduced().get(i).getLocality()}@if(i < distributions.getIntroduced().size() - 1), @endif
							@endfor
							</p>
						@endif
						@if(!distributions.getAbsent().isEmpty())
							<h3>Recorded in error in:</h3>
							<p>
							@for(var i = 0; i < distributions.getAbsent().size(); i++)
								${distributions.getAbsent().get(i).getLocality()}@if(i < distributions.getAbsent().size() - 1), @endif
							@endfor
							</p>
						@endif
						</div>
					</div>
				</div>
			</div>
		</section>
	@endif

	@if(children != null)
		<section id="children" class="c-article-section">
			<h2>
				<button class="btn btn-default c-article-section__title collapser"
					data-toggle="collapse"
					data-target="#children-main"
					aria-expanded="true">
					Accepted ${names.childRankText(taxon)}
				</button>
			</h2>
			<div id="children-main" class="container collapse in">
				<div class="row">
					@if(children.getSources() != null && !children.getSources().isEmpty())
						<aside class="c-article-section__aside">
							<p>Includes ${children.getNonHybridCount()} Accepted ${names.childRankText(taxon)}</p>
							<ul class="c-reference-list">
								<li><span class="glyphicon glyphicon-book" aria-hidden="true"></span></li>
								@for(var source : children.getSources())
								<li>@template.portal.partials.taxon.source_link(source = source, bracketed = false)</li>
								@endfor
							</ul>
						</aside>
					@endif
					<div class="c-article-section__content">
						<ul class="c-synonym-list two-col">
						@for(var child : children.getSorted())
							<li>$unsafe{names.taxonLinkHtml(child)}</li>
						@endfor
						</ul>
					</div>
				</div>
			</div>
		</section>
	@endif

	@if(synonyms != null)
		<section id="synonyms" class="c-article-section">
			<h2>
				<button class="btn btn-default c-article-section__title collapser"
					data-toggle="collapse"
					data-target="#synonyms-main"
					aria-expanded="true">
					Synonyms
				</button>
			</h2>
			<div id="synonyms-main" class="container collapse in">
				<div class="row">
					@if(synonyms.getSources() != null && !synonyms.getSources().isEmpty())
						<aside class="c-article-section__aside">
							<p>Has ${synonyms.getCount()} Synonyms</p>
							<ul class="c-reference-list">
								<li><span class="glyphicon glyphicon-book" aria-hidden="true"></span></li>
								@for(var source : synonyms.getSources())
								<li>@template.portal.partials.taxon.source_link(source = source, bracketed = false)</li>
								@endfor
							</ul>
						</aside>
					@endif
					<div class="c-article-section__content">
						<ul class="c-synonym-list two-col">
						@for(var synonym : synonyms.getSorted())
							<li>$unsafe{names.taxonLinkHtml(synonym)}</li>
						@endfor
						</ul>
					</div>
				</div>
			</div>
		</section>
	@endif

	@if(vernacularNames != null)
		<section id="vernacular-names" class="c-article-section">
			<h2>
				<button class="btn btn-default c-article-section__title collapser"
					data-toggle="collapse"
					data-target="#venacular-names-main"
					aria-expanded="true">
					Common Names
				</button>
			</h2>
			<div id="venacular-names-main" class="container collapse in">
				<div class="row">
					@if(vernacularNames.getSources() != null && !vernacularNames.getSources().isEmpty())
						<aside class="c-article-section__aside">
							<ul class="c-reference-list">
								<li><span class="glyphicon glyphicon-book" aria-hidden="true"></span></li>
								@for(var source : vernacularNames.getSources())
								<li>@template.portal.partials.taxon.source_link(source = source, bracketed = false)</li>
								@endfor
							</ul>
							@if(!vernacularNames.getSynonymsIncluded().isEmpty())
								<p class="includes_data"><b>Includes vernacular names for the synonyms: </b></p>
								<ul class="c-plain-list includes_data">
								@for(var synonym : vernacularNames.getSynonymsIncluded())
									<li>$unsafe{names.taxonLinkHtml(synonym)}</li>
								@endfor
								</ul>
							@endif
						</aside>
					@endif
					<div class="c-article-section__content">
						<dl class="dl-horizontal">
						@for(var entry : vernacularNames.getSortedByLanguage().entrySet())
							<dt>${entry.getKey()}</dt>
							<dd>${String.join(", ", entry.getValue())}</dd>
						@endfor
						</dl>
					</div>
				</div>
			</div>
		</section>
	@endif

	<section id="other-data" class="c-article-section offset">
		<h2>
			<button class="btn btn-default c-article-section__title collapser"
				data-toggle="collapse"
				data-target="#other-data-main"
				aria-expanded="true">
				Other Data
			</button>
		</h2>
		<div id="other-data-main" class="container collapse in">
			<div class="row">
				<div class="c-article-section__content">
					<h3>$unsafe{names.nameAndAuthorText(taxon)} appears in other Kew resources:</h3>
					@if(taxon.isPlantae())
						<div><h4><a target="_blank" href="${taxon.getUri()}">IPNI - The International Plant Names Index</a></h4></div>
					@endif
					@if(taxon.isFungi())
						<div><h4><a target="_blank" href="${taxon.getUri()}">IF - Index Fungorum</a></h4></div>
					@endif
					@if(identifications != null)
						<div>
							<h4>
								<button class="btn btn-default collapser"
									data-toggle="collapse"
									data-target="#determinations"
									aria-expanded="true">
									Herbarium Catalogue (${identificationsCount} records)</button>
							</h4>
							<div id="determinations" class="table-responsive collapse in">
								<table class="table table-hover">
									<thead>
										<tr>
											<th>Date</th>
											<th>Reference</th>
											<th>Identified As</th>
											<th>Barcode</th>
											<th>Type Status</th>
											<th>Has image?</th>
										</tr>
									</thead>
									<tbody>
									@for(var identification : identifications)
										<tr>
											<td>@if(identification.getDate() != null)${identification.getDate()}@endif</td>
											<td>@if(identification.getNotes() != null)${identification.getNotes()}@endif</td>
											<td>@if(identification.getIdentifiedAs() != null)$unsafe{identification.getIdentifiedAs()}@endif</td>
											<td><a href="${identification.getUrl()}" target="_blank">@if(identification.getBarcode() != null)${identification.getBarcode()}@endif</a></td>
											<td>@if(identification.getTypeStatus() != null)${identification.getTypeStatus()}@endif</td>
											<td>@if(identification.isHasImage())Yes@else No@endif</td>
										</tr>
									@endfor
									</tbody>
								</table>
							</div>
						</div>
					@endif
				</div>
			</div>
		</div>
	</section>

	@if(bibliography != null)
		<section id="bibliography" class="c-article-section">
			<h2>
				<button class="btn btn-default c-article-section__title collapser"
					data-toggle="collapse"
					data-target="#bibliography-main"
					aria-expanded="true">
					Bibliography
				</button>
			</h2>
			<div id="bibliography-main" class="container collapse in">
				<script>
					var bibliography = {
						@if(bibliography.getAccepted() != null && !bibliography.getAccepted().isEmpty())accepted: $unsafe{bibliography.getAcceptedJSON()},@endif
						@if(bibliography.getNotAccepted() != null && !bibliography.getNotAccepted().isEmpty())notAccepted: $unsafe{bibliography.getNotAcceptedJSON()},@endif
						@if(bibliography.getLiturature() != null && !bibliography.getLiturature().isEmpty())liturature: $unsafe{bibliography.getLituratureJSON()},@endif
					}
				</script>
				<div class="row">
					@if(bibliography.hasReferences())
						<aside class="c-article-section__aside">
							<div class="bibliography-dropdown">
								<button class="btn btn-default dropdown-toggle" type="button" id="sort-bibliography" data-toggle="dropdown" aria-haspopup="true" aria-expanded="false">
									Sort
									<span class="caret"></span>
								</button>
								<ul class="dropdown-menu" aria-labelledby="sort-bibliography">
									<li><a role="button" id="sort-bibliography-by-citation" class="selected_background" href="#">Alphabetically</a></li>
									<li><a role="button" id="sort-bibliography-by-newest-first" href="#">Newest first</a></li>
									<li><a role="button" id="sort-bibliography-by-oldest-first" href="#">Oldest first</a></li>
								</ul>
							</div>
						</aside>
					@endif
					<div class="c-article-section__content">
						@if(taxon.getNamePublishedInString() != null)
							<h3>First published in ${taxon.getNamePublishedInString()}</h3>
						@endif
						@template.portal.partials.taxon.bibliography(bibliography = bibliography)
					</div>
				</div>
			</div>
		</section>
	@endif

	<section id="sources" class="c-article-section">
		<h2>
			<button class="btn btn-default c-article-section__title collapser"
				data-toggle="collapse"
				data-target="#sources-main"
				aria-expanded="true">
				Sources
			</button>
		</h2>
		<div id="sources-main" class="container collapse in">
			<div class="row">
				<div class="c-article-section__content">
					<ul class="list-unstyled">
					@for(var source : sources.getSorted())
						<li id="source-${source.organisation.getAbbreviation()}">
							<h3 class="taxon__sources-header"><strong>${source.organisation.getTitle()}</strong></h3>
							<p>
							@if(source.organisation.getBibliographicCitation() != null && !source.organisation.getBibliographicCitation().isBlank())
								${source.organisation.getBibliographicCitation()}<br/>
							@endif
							@for(var license : source.licenses)
								@if(license.isNotBlank())
									<small class="text-muted offset">@if(license.rights != null)$unsafe{license.rights} @endif${license.license}</small><br/>
								@endif
							@endfor
							</p>
						</li>
					@endfor
					</ul>
				</div>
			</div>
		</div>
	</section>
	</div>
</main>
`)
