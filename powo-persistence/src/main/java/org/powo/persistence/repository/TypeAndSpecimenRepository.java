package org.powo.persistence.repository;

import java.util.Optional;

import jakarta.persistence.QueryHint;

import org.powo.model.TypeAndSpecimen;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.QueryHints;
import org.springframework.data.repository.query.Param;

public interface TypeAndSpecimenRepository extends BaseRepository<TypeAndSpecimen> {

	Optional<TypeAndSpecimen> findByCatalogNumber(String catalogNumber);

	@QueryHints(@QueryHint(name = "org.hibernate.flushMode", value = "COMMIT"))
	@Query("select t from TypeAndSpecimen t where t.identifier = :identifier")
	Optional<TypeAndSpecimen> findByIdentifierWithCommitFlush(@Param("identifier") String identifier);
}
