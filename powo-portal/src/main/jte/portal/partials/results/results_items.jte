@import org.powo.portal.view.ResultsPage
@import org.powo.portal.view.helpers.NameHelper

@param ResultsPage results
@param NameHelper names

<div class="container container--lines">
	<div class="grid ${results.isLayout("list") ? "grid--rows" : ""}">
	@for(var result : results.response().getResults())
		<article class="c-card ${results.colorTheme(result)}">
			<a href="${result.getUrl()}" class="clearfix">
				<div class="c-card__content">
					<div class="c-card__type">
						<svg class="results-kingdom" xmlns:xlink="http://www.w3.org/1999/xlink">
							<use xlink:href="#${result.getKingdom()}-svg"></use>
						</svg>
						${result.getRank() != null ? result.getRank() : ""}
					</div>
					<p class="c-card__title">$unsafe{names.resultName(result.getName(), result.getAuthor())}</p>
					@if(result.getSynonymOf() != null)
						<p>
							<b>Synonym of</b>: $unsafe{names.resultName(result.getSynonymOf().getName(), result.getSynonymOf().getAuthor())}
						</p>
					@endif
					@if(result.getSnippet() != null && !result.getSnippet().isEmpty())
						<p>
							$unsafe{result.getSnippet()}
						</p>
					@endif
				</div>
				@if(result.getImages() != null && !result.getImages().isEmpty())
					<div class="c-gallery-thumbs">
					@for(var i = 0; i < Math.min(3, result.getImages().size()); i++)
						<figure class="c-gallery-thumbs__img">
							<div class="c-gallery-thumbs__bg">
								<img src="${result.getImages().get(i).get("thumbnail")}" alt="${result.getImages().get(i).get("caption") != null ? result.getImages().get(i).get("caption") : ""}" />
							</div>
						</figure>
					@endfor
					</div>
				@endif
			</a>
		</article>
	@endfor
	</div>
</div>
