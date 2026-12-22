package org.powo.persistence.repository;

import java.util.Optional;

import org.powo.model.TypeAndSpecimen;

public interface TypeAndSpecimenRepository extends BaseRepository<TypeAndSpecimen> {

	Optional<TypeAndSpecimen> findByCatalogNumber(String catalogNumber);
}
