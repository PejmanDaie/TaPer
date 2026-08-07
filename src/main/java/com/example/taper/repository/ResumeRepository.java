package com.example.taper.repository;

import com.example.taper.model.entity.Resume;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.query.Param;
import org.springframework.data.rest.core.annotation.RepositoryRestResource;
import org.springframework.data.rest.core.annotation.RestResource;

import java.util.List;
import java.util.Optional;

@RepositoryRestResource(path = "resumes", collectionResourceRel = "resumes")
public interface ResumeRepository extends JpaRepository<Resume, Long> {

    Optional<Resume> findByName(@Param("name") String name);

    @RestResource(path = "default", rel = "default")
    Optional<Resume> findByIsDefaultTrue();

    @RestResource(path = "recent", rel = "recent")
    List<Resume> findAllByOrderByUploadedAtDesc();
}
