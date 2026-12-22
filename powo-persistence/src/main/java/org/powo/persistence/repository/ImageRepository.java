package org.powo.persistence.repository;

import java.util.List;

import org.powo.model.Image;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ImageRepository extends BaseRepository<Image> {

	@Query("select i from Image i where i.taxon.family = :family order by i.rating desc")
	List<Image> findByFamily(@Param("family") String family, Pageable pageable);

	@Query("select i from Image i where i.taxon.family = :family and i.taxon.genus = :genus "
			+ "order by i.rating desc")
	List<Image> findByFamilyAndGenus(@Param("family") String family, @Param("genus") String genus,
			Pageable pageable);
}
