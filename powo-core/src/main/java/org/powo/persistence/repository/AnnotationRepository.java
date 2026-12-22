package org.powo.persistence.repository;

import java.util.Optional;

import org.powo.model.Annotation;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AnnotationRepository extends BaseRepository<Annotation> {

	@Query(value = "select a.* from annotation a where a.annotatedObjId = :id "
			+ "and a.annotatedObjType = :recordType and a.jobId = :jobId", nativeQuery = true)
	Optional<Annotation> findAnnotation(@Param("recordType") String recordType, @Param("id") Long id,
			@Param("jobId") Long jobId);
}
