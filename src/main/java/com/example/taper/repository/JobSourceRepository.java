package com.example.taper.repository;

import com.example.taper.model.entity.JobSource;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.query.Param;
import org.springframework.data.rest.core.annotation.RepositoryRestResource;
import org.springframework.data.rest.core.annotation.RestResource;

import java.util.List;
import java.util.Optional;

/** Exposed by Spring Data REST at {@code /api/jobSources} — source CRUD needs no controller. */
@RepositoryRestResource(path = "jobSources", collectionResourceRel = "jobSources")
public interface JobSourceRepository extends JpaRepository<JobSource, Long> {

    @RestResource(path = "enabled", rel = "enabled")
    List<JobSource> findByEnabledTrue();

    Optional<JobSource> findByName(@Param("name") String name);
}
