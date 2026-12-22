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
	Optional<Taxon> findByIdentifierWithCommitFlush(@Param("identifier") String identifier);

	List<Taxon> findByParentNameUsageIdentifierOrderByScientificName(String identifier, Pageable pageable);

	List<Taxon> findByParentNameUsageIsNullAndScientificNameIsNotNullAndTaxonomicStatusOrderByScientificName(
			TaxonomicStatus taxonomicStatus, Pageable pageable);
}
