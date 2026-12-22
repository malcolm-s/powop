package org.powo.persistence.repository;

import java.util.Optional;

import org.powo.model.Base;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.NoRepositoryBean;

@NoRepositoryBean
public interface BaseRepository<T extends Base> extends JpaRepository<T, Long> {

	Optional<T> findByIdentifier(String identifier);
}
