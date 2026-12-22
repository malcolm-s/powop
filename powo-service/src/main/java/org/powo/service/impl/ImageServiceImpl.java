/*
 * This is eMonocot, a global online biodiversity information resource.
 *
 * Copyright © 2011–2015 The Board of Trustees of the Royal Botanic Gardens, Kew and The University of Oxford
 *
 * eMonocot is free software: you can redistribute it and/or modify it under the terms of the
 * GNU Affero General Public License as published by the Free Software Foundation, either version 3
 * of the License, or (at your option) any later version.
 *
 * eMonocot is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even
 * the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Affero General Public License for more details.
 *
 * The complete text of the GNU Affero General Public License is in the source repository as the file
 * ‘COPYING’.  It is also available from <http://www.gnu.org/licenses/>.
 */
package org.powo.service.impl;

import java.util.List;

import org.gbif.ecat.voc.Rank;
import org.powo.api.ImageService;
import org.powo.model.Image;
import org.powo.model.Taxon;
import org.powo.persistence.repository.ImageRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ImageServiceImpl extends ServiceImpl<Image, ImageRepository> implements ImageService {

	public ImageServiceImpl(ImageRepository repository) {
		super(repository, Image.class);
	}

	@Override
	@Transactional(readOnly = true)
	public List<Image> getTopImages(Taxon rootTaxon, int n) {
		if (n <= 0 || rootTaxon.getTaxonRank() == null) {
			return List.of();
		}

		var rootImageIds = rootTaxon.getImages().stream().map(Image::getId).toList();
		var pageable = PageRequest.of(0, n + rootImageIds.size());
		List<Image> candidates;

		if (Rank.FAMILY.equals(rootTaxon.getTaxonRank())) {
			candidates = repository.findByTaxon_FamilyOrderByRatingDesc(rootTaxon.getFamily(), pageable);
		} else if (Rank.GENUS.equals(rootTaxon.getTaxonRank())) {
			candidates = repository.findByTaxon_FamilyAndTaxon_GenusOrderByRatingDesc(
					rootTaxon.getFamily(), rootTaxon.getGenus(), pageable);
		} else {
			return List.of();
		}

		return candidates.stream()
				.filter(image -> !rootImageIds.contains(image.getId()))
				.limit(n)
				.toList();
	}
}
