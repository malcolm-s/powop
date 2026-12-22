package org.powo.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.easymock.EasyMock;
import org.gbif.ecat.voc.Rank;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.powo.model.Image;
import org.powo.model.Taxon;
import org.powo.persistence.repository.ImageRepository;
import org.springframework.data.domain.PageRequest;

public class ImageServiceImplTest {

	private ImageRepository repository;

	private ImageServiceImpl service;

	@BeforeEach
	public void setUp() {
		repository = EasyMock.createMock(ImageRepository.class);
		service = new ImageServiceImpl(repository);
	}

	@Test
	public void getTopImagesReturnsEmptyForNonPositiveCount() {
		var root = taxon(Rank.FAMILY);
		EasyMock.replay(repository);

		assertTrue(service.getTopImages(root, 0).isEmpty(), "Non-positive count should return no images");
		EasyMock.verify(repository);
	}

	@Test
	public void getTopImagesReturnsEmptyWhenRankIsNull() {
		var root = new Taxon();
		EasyMock.replay(repository);

		assertTrue(service.getTopImages(root, 5).isEmpty(), "Missing rank should return no images");
		EasyMock.verify(repository);
	}

	@Test
	public void getTopImagesReturnsEmptyForUnsupportedRank() {
		var root = taxon(Rank.SPECIES);
		EasyMock.replay(repository);

		assertTrue(service.getTopImages(root, 5).isEmpty(), "Unsupported rank should return no images");
		EasyMock.verify(repository);
	}

	@Test
	public void getTopImagesForFamilyExcludesRootImagesAndLimits() {
		var root = taxon(Rank.FAMILY);
		var rootImage = imageWithId(1L);
		root.setImages(List.of(rootImage));
		var first = imageWithId(1L);
		var second = imageWithId(2L);
		var third = imageWithId(3L);
		EasyMock.expect(repository.findByFamily("Fagaceae", PageRequest.of(0, 3)))
				.andReturn(List.of(first, second, third));
		EasyMock.replay(repository);

		var images = service.getTopImages(root, 2);
		assertEquals(List.of(second, third), images, "Root image should be skipped and results limited");
		EasyMock.verify(repository);
	}

	@Test
	public void getTopImagesForGenusUsesFamilyAndGenus() {
		var root = taxon(Rank.GENUS);
		var image = imageWithId(4L);
		EasyMock.expect(repository.findByFamilyAndGenus("Fagaceae", "Quercus", PageRequest.of(0, 1)))
				.andReturn(List.of(image));
		EasyMock.replay(repository);

		assertEquals(List.of(image), service.getTopImages(root, 1), "Genus images should be returned");
		EasyMock.verify(repository);
	}

	private static Taxon taxon(Rank rank) {
		var taxon = new Taxon();
		taxon.setTaxonRank(rank);
		taxon.setFamily("Fagaceae");
		taxon.setGenus("Quercus");
		return taxon;
	}

	private static Image imageWithId(long id) {
		var image = new Image();
		image.setId(id);
		return image;
	}
}
