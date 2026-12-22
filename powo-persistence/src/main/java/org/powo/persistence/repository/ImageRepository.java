package org.powo.persistence.repository;

import java.util.List;

import org.powo.model.Image;
import org.springframework.data.domain.Pageable;

public interface ImageRepository extends BaseRepository<Image> {

	List<Image> findByTaxon_FamilyOrderByRatingDesc(String family, Pageable pageable);

	List<Image> findByTaxon_FamilyAndTaxon_GenusOrderByRatingDesc(String family, String genus, Pageable pageable);
}
