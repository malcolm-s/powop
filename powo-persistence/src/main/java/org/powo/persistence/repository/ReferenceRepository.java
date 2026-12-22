package org.powo.persistence.repository;

import java.util.Optional;

import jakarta.persistence.QueryHint;

import org.powo.model.Reference;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.QueryHints;
import org.springframework.data.repository.query.Param;

public interface ReferenceRepository extends BaseRepository<Reference> {

	Optional<Reference> findByBibliographicCitation(String bibliographicCitation);

	@QueryHints(@QueryHint(name = "org.hibernate.flushMode", value = "COMMIT"))
	@Query("select r from Reference r where r.identifier = :identifier")
	Optional<Reference> findByIdentifierWithCommitFlush(@Param("identifier") String identifier);
}
