package org.powo.persistence.repository;

import java.util.List;
import java.util.Set;

import org.gbif.ecat.voc.Rank;
import org.powo.model.Taxon;
import org.powo.model.constants.Location;
import org.powo.model.constants.TaxonomicStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TaxonRepository extends BaseRepository<Taxon> {

	String ACCEPTED_NAME_FILTER = " where t.taxonRank = :rank and t.taxonomicStatus in :statuses "
			+ "and t.scientificName is not null and t.scientificName <> '' ";

	String SITE_FILTER = "and ("
			+ "t.id in (select a_taxon.id from Taxon a_taxon join a_taxon.authorities a "
			+ "where a.identifier = :organisationIdentifier) "
			+ "or (t.kingdom = :kingdom and t.id in ("
			+ "select d_taxon.id from Taxon d_taxon join d_taxon.distribution d "
			+ "where d.location in :locations))) ";

	@Query("select t from Taxon t where t.parentNameUsage.identifier = :identifier order by t.scientificName")
	List<Taxon> findChildren(@Param("identifier") String identifier, Pageable pageable);

	@Query("select t from Taxon t where t.parentNameUsage is null and t.scientificName is not null "
			+ "and t.taxonomicStatus = :status order by t.scientificName")
	List<Taxon> findAcceptedRoots(@Param("status") TaxonomicStatus status, Pageable pageable);

	@Query(value = "select t.scientificName from Taxon t" + ACCEPTED_NAME_FILTER
			+ "and t.kingdom = :kingdom order by lower(t.scientificName), t.id",
			countQuery = "select count(t) from Taxon t" + ACCEPTED_NAME_FILTER
			+ "and t.kingdom = :kingdom")
	Page<String> findAcceptedNamesInKingdom(
			@Param("rank") Rank rank,
			@Param("statuses") List<TaxonomicStatus> statuses,
			@Param("kingdom") String kingdom,
			Pageable pageable);

	@Query(value = "select t.scientificName from Taxon t" + ACCEPTED_NAME_FILTER + SITE_FILTER
			+ "order by lower(t.scientificName), t.id",
			countQuery = "select count(t) from Taxon t" + ACCEPTED_NAME_FILTER + SITE_FILTER)
	Page<String> findAcceptedNamesForSite(
			@Param("rank") Rank rank,
			@Param("statuses") List<TaxonomicStatus> statuses,
			@Param("kingdom") String kingdom,
			@Param("organisationIdentifier") String organisationIdentifier,
			@Param("locations") Set<Location> locations,
			Pageable pageable);
}
