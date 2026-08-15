package com.example.taper.service;

import com.example.taper.model.entity.JobAd;
import com.example.taper.model.entity.JobSource;
import com.example.taper.model.record.JobPosting;
import com.example.taper.model.record.MatchResult;
import com.example.taper.repository.JobAdRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Handles persistence of job ads to both relational DB and vector store.
 * Deduplicates by content hash to avoid storing the same job multiple times.
 */
@Service
public class JobPersistenceService {

    private static final Logger log = LoggerFactory.getLogger(JobPersistenceService.class);

    private final JobAdRepository jobAdRepository;
    private final VectorStoreService vectorStoreService;
    private final JobScoringService scoringService;

    public JobPersistenceService(JobAdRepository jobAdRepository, VectorStoreService vectorStoreService,
                                 JobScoringService scoringService) {
        this.jobAdRepository = jobAdRepository;
        this.vectorStoreService = vectorStoreService;
        this.scoringService = scoringService;
    }

    /**
     * Saves a job ad if it's new (content not yet seen) or updates if duplicate.
     * Automatically handles vector store synchronization.
     *
     * @param source the job source this was scraped from
     * @param posting the raw scraped job posting
     * @param matchResult the LLM-scored match result
     * @return the saved JobAd entity
     */
    @Transactional
    public JobAd saveJobAd(JobSource source, JobPosting posting, MatchResult matchResult) {
        String contentHash = computeContentHash(posting.rawDescription());
        String jobUrl = posting.sourceUrl();
        Instant now = Instant.now();

        // Check if we've already seen this exact content
        if (jobAdRepository.existsByContentHash(contentHash)) {
            log.debug("Job ad already exists (content hash: {}), skipping storage", contentHash);
            JobAd duplicate = jobAdRepository.findAll().stream()
                    .filter(ad -> contentHash.equals(ad.getContentHash()))
                    .findFirst()
                    .orElse(null);
            if (duplicate != null) scoringService.score(duplicate, posting.rawDescription());
            return duplicate;
        }

        // Check if we've already seen this URL (different content, same URL)
        if (jobAdRepository.existsByJobUrl(jobUrl)) {
            log.debug("Job URL already exists: {}, updating with new content", jobUrl);
            JobAd existing = jobAdRepository.findAll().stream()
                    .filter(ad -> jobUrl.equals(ad.getJobUrl()))
                    .findFirst()
                    .orElse(null);
            if (existing != null) {
                // Clean up old vector store entry
                if (existing.getVectorId() != null) {
                    vectorStoreService.deleteJobAd(existing.getVectorId());
                }
                updateJobAd(existing, posting, matchResult, contentHash, now);
                JobAd updated = jobAdRepository.save(existing);
                scoringService.score(updated, posting.rawDescription());
                return updated;
            }
        }

        // New job ad - create and store
        JobAd jobAd = JobAd.from(source, posting, matchResult, contentHash, null, now);
        JobAd saved = jobAdRepository.save(jobAd);

        // Store in vector store for semantic search
        String vectorId = vectorStoreService.storeJobAd(saved);
        saved.setVectorId(vectorId);
        saved = jobAdRepository.save(saved);
        scoringService.score(saved, posting.rawDescription());

        log.info("Saved new job ad: {} ({}); score: {}; vector ID: {}",
                jobAd.getTitle(), jobAd.getCompany(), jobAd.getMatchScore(), vectorId);

        return saved;
    }

    /**
     * Saves multiple job ads in batch.
     *
     * @param source the job source
     * @param postings the scraped job postings
     * @param matchResults successfully scored results; failed matches may be absent
     * @return list of saved JobAd entities
     */
    @Transactional
    public List<JobAd> saveJobAds(JobSource source, List<JobPosting> postings, List<MatchResult> matchResults) {
        Map<String, MatchResult> resultsByUrl = new HashMap<>();
        for (MatchResult result : matchResults) {
            if (result != null && result.sourceUrl() != null) {
                resultsByUrl.put(result.sourceUrl(), result);
            }
        }

        List<JobAd> saved = new java.util.ArrayList<>();
        for (JobPosting posting : postings) {
            MatchResult result = resultsByUrl.get(posting.sourceUrl());
            if (result == null) {
                log.warn("Dropping unmatched posting {}; the other successfully matched jobs will still be stored",
                        posting.sourceUrl());
                continue;
            }
            JobAd jobAd = saveJobAd(source, posting, result);
            if (jobAd != null) {
                saved.add(jobAd);
            }
        }
        return saved;
    }

    /**
     * Removes a job ad from both relational and vector store.
     *
     * @param jobAdId the ID of the job ad to delete
     */
    @Transactional
    public void deleteJobAd(Long jobAdId) {
        jobAdRepository.findById(jobAdId).ifPresent(jobAd -> {
            if (jobAd.getVectorId() != null) {
                vectorStoreService.deleteJobAd(jobAd.getVectorId());
            }
            jobAdRepository.delete(jobAd);
            log.info("Deleted job ad: {} (ID: {})", jobAd.getTitle(), jobAdId);
        });
    }

    /**
     * Computes a stable hash of the job description to detect duplicates.
     * Normalizes whitespace to catch repostings with minor formatting changes.
     */
    private String computeContentHash(String content) {
        if (content == null || content.isBlank()) {
            return "";
        }

        // Normalize: lowercase, trim, collapse whitespace
        String normalized = content.toLowerCase().trim().replaceAll("\\s+", " ");

        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(normalized.getBytes(StandardCharsets.UTF_8));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(hash);
        } catch (NoSuchAlgorithmException e) {
            log.error("SHA-256 not available", e);
            throw new RuntimeException(e);
        }
    }

    /**
     * Updates an existing job ad with new content.
     */
    private void updateJobAd(JobAd jobAd, JobPosting posting, MatchResult matchResult,
                             String contentHash, Instant now) {
        jobAd.setContentHash(contentHash);
        jobAd.setTitle(trim(matchResult.jobTitle(), 300));
        jobAd.setCompany(trim(matchResult.company(), 200));
        jobAd.setLocation(trim(matchResult.location(), 200));
        jobAd.setEmploymentType(trim(matchResult.employmentType(), 60));
        jobAd.setSeniority(trim(matchResult.seniority(), 60));
        jobAd.setRemotePolicy(trim(matchResult.remotePolicy(), 120));
        jobAd.setYearsExperienceRequired(matchResult.yearsExperienceRequired());
        jobAd.setMatchScore(matchResult.matchScore());
        jobAd.setCategory(matchResult.category());
        jobAd.setSummary(trim(matchResult.summary(), 1_000));
        jobAd.setReasoning(trim(matchResult.reasoning(), 2_000));
        jobAd.setMatchedSkills(truncateEach(matchResult.matchedSkills()));
        jobAd.setMissingSkills(truncateEach(matchResult.missingSkills()));
        jobAd.setScoredAt(now);
    }

    private String trim(String value, int maxLength) {
        if (value == null) {
            return null;
        }
        String stripped = value.strip();
        return stripped.length() <= maxLength ? stripped : stripped.substring(0, maxLength);
    }

    private List<String> truncateEach(List<String> values) {
        if (values == null) {
            return List.of();
        }
        return values.stream().map(v -> trim(v, 120)).toList();
    }
}
