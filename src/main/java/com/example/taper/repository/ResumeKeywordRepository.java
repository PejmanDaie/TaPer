package com.example.taper.repository;
import com.example.taper.model.entity.ResumeKeyword;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface ResumeKeywordRepository extends JpaRepository<ResumeKeyword, Long> {
    List<ResumeKeyword> findByResumeIdOrderByKeyword(Long resumeId);
    void deleteByResumeId(Long resumeId);
}
