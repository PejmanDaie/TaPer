package com.example.taper.repository;

import com.example.taper.model.MatchCategory;
import com.example.taper.model.entity.JobAd;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.query.Param;
import org.springframework.data.rest.core.annotation.RepositoryRestResource;
import org.springframework.data.rest.core.annotation.RestResource;

import java.util.List;

/** Exposed by Spring Data REST at {@code /api/jobAds}. */
@RepositoryRestResource(path = "jobAds", collectionResourceRel = "jobAds")
public interface JobAdRepository extends JpaRepository<JobAd, Long> {

    boolean existsByJobUrl(@Param("jobUrl") String jobUrl);

    boolean existsByContentHash(@Param("contentHash") String contentHash);

    @RestResource(path = "byCategory", rel = "byCategory")
    List<JobAd> findByCategoryOrderByMatchScoreDesc(@Param("category") MatchCategory category);

    @RestResource(path = "shortlist", rel = "shortlist")
    List<JobAd> findByMatchScoreGreaterThanEqualOrderByMatchScoreDesc(@Param("minScore") int minScore,
                                                                     Pageable pageable);

    long countByMatchScoreGreaterThanEqual(int minScore);

    @RestResource(path = "byScoreRange", rel = "byScoreRange")
    List<JobAd> findByMatchScoreBetweenOrderByMatchScoreDesc(@Param("minScore") int minScore,
                                                             @Param("maxScore") int maxScore);
}
