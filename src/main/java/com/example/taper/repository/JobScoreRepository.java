package com.example.taper.repository;
import com.example.taper.model.entity.JobScore;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
public interface JobScoreRepository extends JpaRepository<JobScore,Long> {
    Optional<JobScore> findByJobAdIdAndResumeId(Long jobAdId, Long resumeId);
}
