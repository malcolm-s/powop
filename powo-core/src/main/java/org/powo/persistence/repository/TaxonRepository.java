package org.powo.persistence.repository;

import java.util.List;

import org.powo.model.Taxon;
import org.powo.model.constants.TaxonomicStatus;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TaxonRepository extends BaseRepository<Taxon> {

	@Query("select t from Taxon t where t.parentNameUsage.identifier = :identifier order by t.scientificName")
	List<Taxon> findChildren(@Param("identifier") String identifier, Pageable pageable);

	@Query("select t from Taxon t where t.parentNameUsage is null and t.scientificName is not null "
			+ "and t.taxonomicStatus = :status order by t.scientificName")
	List<Taxon> findAcceptedRoots(@Param("status") TaxonomicStatus status, Pageable pageable);
}
