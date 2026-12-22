package org.powo.persistence.repository;

import org.powo.model.Description;
import org.springframework.data.jpa.repository.Query;

public interface DescriptionRepository extends BaseRepository<Description> {

	@Query(value = "select count(*) from (select count(*) from description group by taxon_id, authority_id) a", nativeQuery = true)
	long countAccounts();
}
