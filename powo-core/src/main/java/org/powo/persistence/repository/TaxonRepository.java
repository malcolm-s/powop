package org.powo.persistence.repository;

import java.util.List;
import java.util.Optional;

import jakarta.persistence.QueryHint;

import org.powo.model.Taxon;
import org.powo.model.constants.TaxonomicStatus;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.QueryHints;
import org.springframework.data.repository.query.Param;

public interface TaxonRepository extends BaseRepository<Taxon> {

	@QueryHints(@QueryHint(name = "org.hibernate.flushMode", value = "COMMIT"))
	@Query("select t from Taxon t where t.identifier = :identifier")
	Optional<Taxon> findByIdentifierNoFlush(@Param("identifier") String identifier);

	@QueryHints(@QueryHint(name = "org.hibernate.flushMode", value = "COMMIT"))
	@Query("select t.id from Taxon t where t.identifier = :identifier")
	Optional<Long> findIdByIdentifier(@Param("identifier") String identifier);

	@Query("select t from Taxon t where t.parentNameUsage.identifier = :identifier order by t.scientificName")
	List<Taxon> findChildren(@Param("identifier") String identifier, Pageable pageable);

	@Query("select t from Taxon t where t.parentNameUsage is null and t.scientificName is not null "
			+ "and t.taxonomicStatus = :status order by t.scientificName")
	List<Taxon> findAcceptedRoots(@Param("status") TaxonomicStatus status, Pageable pageable);
}
