package org.powo.portal.service;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;

import org.powo.model.constants.TaxonomicStatus;
import org.powo.persistence.repository.TaxonRepository;
import org.powo.portal.view.BrowseLink;
import org.powo.portal.view.BrowsePage;
import org.powo.portal.view.BrowseRank;
import org.powo.site.BrowseFilter;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

@Service
public class BrowseService {

	public static final int PAGE_SIZE = 50;

	private static final List<TaxonomicStatus> ACCEPTED_STATUSES = List.of(
			TaxonomicStatus.Accepted, TaxonomicStatus.PartiallyAccepted);

	private final TaxonRepository taxa;

	public BrowseService(TaxonRepository taxa) {
		this.taxa = taxa;
	}

	public BrowsePage page(BrowseFilter filter, BrowseRank rank, int page) {
		var currentPage = Math.max(page, 1);
		var pageable = PageRequest.of(currentPage - 1, PAGE_SIZE);
		var names = names(filter, rank, pageable);
		var links = names.getContent().stream()
				.map(name -> new BrowseLink(name, searchUrl(rank, name)))
				.toList();
		return new BrowsePage(links, currentPage, names.getTotalPages(), names.getTotalElements());
	}

	private Page<String> names(BrowseFilter filter, BrowseRank rank, Pageable pageable) {
		if (filter.organisationIdentifier() == null) {
			return taxa.findAcceptedNamesInKingdom(rank.taxonRank(), ACCEPTED_STATUSES, filter.kingdom(), pageable);
		}
		return taxa.findAcceptedNamesForSite(rank.taxonRank(), ACCEPTED_STATUSES, filter.kingdom(),
				filter.organisationIdentifier(), filter.locations(), pageable);
	}

	private String searchUrl(BrowseRank rank, String name) {
		return "/results?" + URLEncoder.encode(rank.searchField(), StandardCharsets.UTF_8) + "="
				+ URLEncoder.encode(name, StandardCharsets.UTF_8);
	}
}
