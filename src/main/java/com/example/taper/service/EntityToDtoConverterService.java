package com.example.taper.service;

import com.example.taper.model.dto.JobAdDTO;
import com.example.taper.model.dto.JobSourceDTO;
import com.example.taper.model.dto.ResumeDTO;
import com.example.taper.model.entity.JobAd;
import com.example.taper.model.entity.JobSource;
import com.example.taper.model.entity.Resume;
import org.springframework.stereotype.Service;

@Service
public class EntityToDtoConverterService {

    public JobAdDTO toJobAdDTO(JobAd jobAd) {
        if (jobAd == null) {
            return null;
        }
        return new JobAdDTO(
                jobAd.getId(),
                jobAd.getJobUrl(),
                jobAd.getTitle(),
                jobAd.getCompany(),
                jobAd.getLocation(),
                jobAd.getEmploymentType(),
                jobAd.getSeniority(),
                jobAd.getRemotePolicy(),
                jobAd.getYearsExperienceRequired(),
                jobAd.getMatchScore(),
                jobAd.getCategory() != null ? jobAd.getCategory().toString() : null,
                jobAd.getSummary(),
                jobAd.getReasoning(),
                jobAd.getMatchedSkills(),
                jobAd.getMissingSkills(),
                jobAd.getScrapedAt(),
                jobAd.getScoredAt(),
                jobAd.getSource() != null ? jobAd.getSource().getId() : null
        );
    }

    public JobSourceDTO toJobSourceDTO(JobSource jobSource) {
        if (jobSource == null) {
            return null;
        }
        return new JobSourceDTO(
                jobSource.getId(),
                jobSource.getName(),
                jobSource.getType() != null ? jobSource.getType().toString() : null,
                jobSource.isEnabled(),
                jobSource.getListingUrl(),
                jobSource.getLinkSelector(),
                jobSource.getKeywords(),
                jobSource.getLocation(),
                jobSource.getMaxJobsPerRun(),
                jobSource.getMinDelayMillis(),
                jobSource.isRespectRobots(),
                jobSource.getLastRunAt(),
                jobSource.getNotes()
        );
    }

    public ResumeDTO toResumeDTO(Resume resume) {
        if (resume == null) {
            return null;
        }
        return new ResumeDTO(
                resume.getId(),
                resume.getName(),
                resume.getOriginalFileName(),
                resume.getUploadedAt(),
                resume.getTailoredAt(),
                resume.getJobDescription(),
                resume.isDefault()
        );
    }
}
