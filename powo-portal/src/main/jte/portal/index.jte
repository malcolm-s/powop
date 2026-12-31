@import java.util.List
@import java.util.Locale
@import java.util.Map
@import org.powo.portal.view.FeaturedTaxaSection
@import org.powo.portal.view.PortalPage
@import org.powo.portal.view.helpers.ImageHelper
@import org.springframework.context.MessageSource

@param PortalPage layout
@param List<FeaturedTaxaSection> featuredTaxaSections
@param Map<String, String> counts
@param ImageHelper images
@param MessageSource messages
@param Locale locale

@template.portal.layout(page = layout, content = @`
<main role="main" id="main">
	<div class="main-content home__hero-content">
		<div class="central">
			<div class="central-items">
				<div class="c-intro">
					@template.portal.partials.site.site_intro(siteId = layout.siteId(), counts = counts)
				</div>
				<div class="home__search-container" tabindex="-1">
					@template.portal.partials.search_box(search = layout.search(), showAdvanced = true)
				</div>
				<div class="form-inline--search">
					@template.portal.partials.site.site_cross_help(siteId = layout.siteId())
				</div>
			</div>
		</div>
		@template.portal.partials.site.site_intro_image(siteId = layout.siteId())
	</div>
	<div class="featured-taxa-sections">
	@for(var section : featuredTaxaSections)
		<div class="featured-taxa-section__header">
			<h2>${section.getTitle()}</h2>
			<div class="view-all">
				<a href="/results?q=">View all ${messages.getMessage("site.organism.name.plural", null, locale)}</a>
			</div>
		</div>
		<div class="featured-taxa">
			<div class="row">
			@for(var featured : section.getFeaturedTaxa())
				@if(featured.getTaxon() != null)
				<div class="col col-md-4">
					<a class="featured-taxon" href="/taxon/${featured.getTaxon().getIdentifier()}">
						<div class="featured-taxon__image-container">
						@if(featured.getFeaturedImage() != null)
							<img class="featured-taxon__image" src="${images.imageToThumbnailUrl(featured.getFeaturedImage()).toString()}" alt="">
						@else
							<div class="featured-taxon__image-placeholder"></div>
						@endif
						</div>
						<div class="featured-taxon__rank">${featured.getTaxon().getTaxonRank()}</div>
						<div class="featured-taxon__name">${featured.getTaxon().getScientificName()} ${featured.getTaxon().getScientificNameAuthorship()}</div>
						<div class="featured-taxon__summary">
							@if(featured.getSummary() != null)
								$unsafe{featured.getSummary()}
							@endif
						</div>
					</a>
				</div>
				@endif
			@endfor
			</div>
		</div>
	@endfor
	</div>
</main>
`)
