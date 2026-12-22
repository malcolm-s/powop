package org.powo.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;

import org.easymock.EasyMock;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.powo.model.Taxon;
import org.powo.model.constants.TaxonomicStatus;
import org.powo.model.exception.NotFoundException;
import org.powo.persistence.repository.TaxonRepository;
import org.springframework.data.domain.Example;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

public class TaxonServiceImplTest {

	private TaxonRepository repository;

	private TaxonServiceImpl service;

	private Taxon taxon;

	@BeforeEach
	public void setUp() {
		repository = EasyMock.createMock(TaxonRepository.class);
		service = new TaxonServiceImpl(repository);
		taxon = new Taxon();
		taxon.setIdentifier("taxon-1");
	}

	@Test
	public void loadChildrenReturnsAcceptedRootsWhenIdentifierIsNull() {
		var roots = List.of(taxon);
		EasyMock.expect(repository.findAcceptedRoots(TaxonomicStatus.Accepted, Pageable.unpaged()))
				.andReturn(roots);
		EasyMock.replay(repository);

		assertSame(roots, service.loadChildren(null, null, null), "Accepted roots should be returned");
		EasyMock.verify(repository);
	}

	@Test
	public void loadChildrenReturnsChildrenWithPaging() {
		var children = List.of(taxon);
		EasyMock.expect(repository.findChildren("parent", PageRequest.of(2, 10))).andReturn(children);
		EasyMock.replay(repository);

		assertSame(children, service.loadChildren("parent", 10, 2), "Children should be returned");
		EasyMock.verify(repository);
	}

	@Test
	public void loadChildrenDefaultsPageNumberToZero() {
		var children = List.of(taxon);
		EasyMock.expect(repository.findChildren("parent", PageRequest.of(0, 5))).andReturn(children);
		EasyMock.replay(repository);

		assertSame(children, service.loadChildren("parent", 5, null), "Children should be returned");
		EasyMock.verify(repository);
	}

	@Test
	public void searchByExampleReturnsMatchingTaxa() {
		var matches = List.of(taxon);
		EasyMock.expect(repository.findAll(EasyMock.isA(Example.class))).andReturn(matches);
		EasyMock.replay(repository);

		var page = service.searchByExample(taxon, true, true);
		assertEquals(matches, page.getResults(), "Matching taxa should be returned");
		assertEquals(0, page.getPage(), "Page should be zero");
		assertEquals(1, page.getPerPage(), "Page size should match result count");
		EasyMock.verify(repository);
	}

	@Test
	public void loadByIdentifierReturnsTaxon() {
		EasyMock.expect(repository.findByIdentifier("taxon-1")).andReturn(Optional.of(taxon));
		EasyMock.replay(repository);

		assertSame(taxon, service.load("taxon-1"), "Taxon should be loaded by identifier");
		EasyMock.verify(repository);
	}

	@Test
	public void loadMissingIdentifierThrowsNotFound() {
		EasyMock.expect(repository.findByIdentifier("missing")).andReturn(Optional.empty());
		EasyMock.replay(repository);

		var exception = assertThrows(NotFoundException.class, () -> service.load("missing"));
		assertEquals("Taxon[missing] not found", exception.getMessage());
		EasyMock.verify(repository);
	}

	@Test
	public void loadByIdReturnsTaxon() {
		EasyMock.expect(repository.findById(1L)).andReturn(Optional.of(taxon));
		EasyMock.replay(repository);

		assertSame(taxon, service.load(1L), "Taxon should be loaded by id");
		EasyMock.verify(repository);
	}

	@Test
	public void loadMissingIdThrowsNotFound() {
		EasyMock.expect(repository.findById(2L)).andReturn(Optional.empty());
		EasyMock.replay(repository);

		var exception = assertThrows(NotFoundException.class, () -> service.load(2L));
		assertEquals("Taxon[2] not found", exception.getMessage());
		EasyMock.verify(repository);
	}

	@Test
	public void findReturnsNullWhenMissing() {
		EasyMock.expect(repository.findByIdentifier("missing")).andReturn(Optional.empty());
		EasyMock.expect(repository.findById(2L)).andReturn(Optional.empty());
		EasyMock.replay(repository);

		assertNull(service.find("missing"), "Missing identifier should return null");
		assertNull(service.find(2L), "Missing id should return null");
		EasyMock.verify(repository);
	}

	@Test
	public void saveDelegatesToRepository() {
		EasyMock.expect(repository.save(taxon)).andReturn(taxon);
		EasyMock.replay(repository);

		assertSame(taxon, service.save(taxon), "Saved taxon should be returned");
		EasyMock.verify(repository);
	}

	@Test
	public void deleteByIdDelegatesToRepository() {
		repository.deleteById(1L);
		EasyMock.expectLastCall();
		EasyMock.replay(repository);

		service.deleteById(1L);
		EasyMock.verify(repository);
	}

	@Test
	public void deleteDelegatesToRepository() {
		EasyMock.expect(repository.findByIdentifier("taxon-1")).andReturn(Optional.of(taxon));
		repository.delete(taxon);
		EasyMock.expectLastCall();
		EasyMock.replay(repository);

		service.delete("taxon-1");
		EasyMock.verify(repository);
	}

	@Test
	public void listReturnsEmptyPageWhenThereAreNoResults() {
		EasyMock.expect(repository.count()).andReturn(0L);
		EasyMock.replay(repository);

		var page = service.list(null, null);
		assertTrue(page.getResults().isEmpty(), "Empty result should give an empty page");
		assertEquals(0, page.getPage(), "Page should be zero");
		assertEquals(0, page.getPerPage(), "Page size should be zero");
		EasyMock.verify(repository);
	}

	@Test
	public void listReturnsAllResultsWhenSizeIsNull() {
		var results = List.of(taxon);
		EasyMock.expect(repository.count()).andReturn(1L);
		EasyMock.expect(repository.findAll()).andReturn(results);
		EasyMock.replay(repository);

		var page = service.list(null, null);
		assertEquals(results, page.getResults(), "All results should be returned");
		assertEquals(0, page.getPage(), "Page should default to zero");
		assertEquals(1, page.getPerPage(), "Page size should match result count");
		EasyMock.verify(repository);
	}

	@Test
	public void listUsesRequestedPageAndSize() {
		var results = List.of(taxon);
		EasyMock.expect(repository.count()).andReturn(5L);
		EasyMock.expect(repository.findAll(PageRequest.of(1, 2)))
				.andReturn(new PageImpl<>(results));
		EasyMock.replay(repository);

		var page = service.list(1, 2);
		assertEquals(results, page.getResults(), "Paged results should be returned");
		assertEquals(1, page.getPage(), "Requested page should be used");
		assertEquals(2, page.getPerPage(), "Requested size should be used");
		EasyMock.verify(repository);
	}

	@Test
	public void listAndCountDelegateToRepository() {
		var results = List.of(taxon);
		EasyMock.expect(repository.findAll()).andReturn(results);
		EasyMock.expect(repository.count()).andReturn(3L);
		EasyMock.replay(repository);

		assertEquals(results, service.list(), "All taxa should be listed");
		assertEquals(3L, service.count(), "Count should come from repository");
		EasyMock.verify(repository);
	}
}
