package org.powo.persistence.repository;

import java.util.Optional;

import org.powo.model.Reference;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ReferenceRepository extends BaseRepository<Reference> {

	Optional<Reference> findByBibliographicCitation(String bibliographicCitation);

	@Modifying
	@Query(value = "insert ignore into taxon_reference (references_id, taxon_id) "
			+ "select r.id, t.id from reference r, taxon t "
			+ "where r.identifier = :referenceIdentifier and t.identifier = :taxonIdentifier",
			nativeQuery = true)
	int linkTaxon(@Param("referenceIdentifier") String referenceIdentifier,
			@Param("taxonIdentifier") String taxonIdentifier);
}
