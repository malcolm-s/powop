package org.powo.portal.service;

import static org.easymock.EasyMock.capture;
import static org.easymock.EasyMock.createMock;
import static org.easymock.EasyMock.eq;
import static org.easymock.EasyMock.expect;
import static org.easymock.EasyMock.replay;
import static org.easymock.EasyMock.verify;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.easymock.EasyMock;
import org.gbif.ecat.voc.Rank;
import org.junit.jupiter.api.Test;
import org.powo.model.constants.TaxonomicStatus;
import org.powo.persistence.repository.TaxonRepository;
import org.powo.portal.view.BrowseRank;
import org.powo.site.BrowseFilter;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

class BrowseServiceTest {

	private static final List<TaxonomicStatus> ACCEPTED = List.of(
			TaxonomicStatus.Accepted, TaxonomicStatus.PartiallyAccepted);

	@Test
	void buildsFamilyLinksAndPaginationFromDatabase() {
		var taxa = (TaxonRepository) createMock(TaxonRepository.class);
		var service = new BrowseService(taxa);
		var pageable = EasyMock.<Pageable>newCapture();
		var results = new PageImpl<>(List.of("Asteraceae"), PageRequest.of(1, 50), 120);

		expect(taxa.findAcceptedNamesInKingdom(eq(Rank.FAMILY), eq(ACCEPTED), eq("Plantae"), capture(pageable)))
				.andReturn(results);
		replay(taxa);

		var page = service.page(BrowseFilter.forKingdom("Plantae"), BrowseRank.FAMILY, 2);

		verify(taxa);
		assertEquals(1, page.links().size());
		assertEquals("Asteraceae", page.links().get(0).name());
		assertEquals("/results?q=family%3AAsteraceae", page.links().get(0).url());
		assertEquals(2, page.page());
		assertEquals(3, page.totalPages());
		assertEquals(120, page.total());
		assertEquals(1, pageable.getValue().getPageNumber());
		assertEquals(50, pageable.getValue().getPageSize());
	}

	@Test
	void buildsGenusLinksForColombianSite() {
		var taxa = (TaxonRepository) createMock(TaxonRepository.class);
		var service = new BrowseService(taxa);
		var pageable = EasyMock.<Pageable>newCapture();
		var filter = BrowseFilter.forColombianSite("Plantae", "UsefulPlantsandFungiOfColombia");
		var results = new PageImpl<>(List.of("Carex"), PageRequest.of(0, 50), 75);

		expect(taxa.findAcceptedNamesForSite(eq(Rank.GENUS), eq(ACCEPTED), eq("Plantae"),
				eq("UsefulPlantsandFungiOfColombia"), eq(filter.locations()), capture(pageable)))
				.andReturn(results);
		replay(taxa);

		var page = service.page(filter, BrowseRank.GENUS, 1);

		verify(taxa);
		assertEquals(1, page.links().size());
		assertEquals("Carex", page.links().get(0).name());
		assertEquals("/results?q=genus%3ACarex", page.links().get(0).url());
		assertEquals(1, page.page());
		assertEquals(2, page.totalPages());
		assertEquals(75, page.total());
		assertEquals(0, pageable.getValue().getPageNumber());
		assertEquals(50, pageable.getValue().getPageSize());
	}

	@Test
	void returnsEmptyPageWhenNoNamesExist() {
		var taxa = (TaxonRepository) createMock(TaxonRepository.class);
		var service = new BrowseService(taxa);
		expect(taxa.findAcceptedNamesInKingdom(eq(Rank.FAMILY), eq(ACCEPTED), eq("Plantae"),
				eq(PageRequest.of(0, 50))))
				.andReturn(Page.empty(PageRequest.of(0, 50)));
		replay(taxa);

		var page = service.page(BrowseFilter.forKingdom("Plantae"), BrowseRank.FAMILY, 1);

		verify(taxa);
		assertTrue(page.links().isEmpty());
		assertEquals(1, page.page());
		assertEquals(0, page.totalPages());
		assertEquals(0, page.total());
	}
}
