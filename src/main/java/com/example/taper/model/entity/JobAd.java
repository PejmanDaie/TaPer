package com.example.taper.model.entity;

import com.example.taper.model.MatchCategory;
import com.example.taper.model.record.JobPosting;
import com.example.taper.model.record.MatchResult;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * A scraped and scored job ad. The relational row is for querying and for skipping work we have
 * already paid for; the ad's text lives in the vector store under {@link #vectorId}.
 */
@Entity
@Table(name = "job_ad", indexes = {
        @Index(name = "idx_job_ad_content_hash", columnList = "contentHash"),
        @Index(name = "idx_job_ad_score", columnList = "matchScore")
})
public class JobAd {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "source_id")
    private JobSource source;

    @Column(nullable = false, unique = true, length = 1000)
    private String jobUrl;

    /** SHA-256 of the normalised description: catches the same ad reposted under a new URL. */
    @Column(nullable = false, length = 64)
    private String contentHash;

    /** Id of the matching {@code Document} in the vector store, derived from {@link #contentHash}. */
    @Column(length = 64)
    private String vectorId;

    @Column(length = 300)
    private String title;

    @Column(length = 200)
    private String company;

    @Column(length = 200)
    private String location;

    @Column(length = 60)
    private String employmentType;

    @Column(length = 60)
    private String seniority;

    @Column(length = 120)
    private String remotePolicy;

    private Integer yearsExperienceRequired;

    private int matchScore;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private MatchCategory category = MatchCategory.MISMATCH;

    @Column(length = 1000)
    private String summary;

    @Column(length = 2000)
    private String reasoning;

    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(name = "job_ad_matched_skill", joinColumns = @JoinColumn(name = "job_ad_id"))
    @Column(name = "skill", length = 120)
    private List<String> matchedSkills = new ArrayList<>();

    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(name = "job_ad_missing_skill", joinColumns = @JoinColumn(name = "job_ad_id"))
    @Column(name = "skill", length = 120)
    private List<String> missingSkills = new ArrayList<>();

    private Instant scrapedAt;

    private Instant scoredAt;

    protected JobAd() {
        // for JPA
    }

    public static JobAd from(JobSource source, JobPosting posting, MatchResult match,
                            String contentHash, String vectorId, Instant now) {
        JobAd ad = new JobAd();
        ad.source = source;
        ad.jobUrl = posting.sourceUrl();
        ad.contentHash = contentHash;
        ad.vectorId = vectorId;
        ad.title = trim(match.jobTitle(), 300);
        ad.company = trim(match.company(), 200);
        ad.location = trim(match.location(), 200);
        ad.employmentType = trim(match.employmentType(), 60);
        ad.seniority = trim(match.seniority(), 60);
        ad.remotePolicy = trim(match.remotePolicy(), 120);
        ad.yearsExperienceRequired = match.yearsExperienceRequired();
        ad.matchScore = match.matchScore();
        ad.category = match.category();
        ad.summary = trim(match.summary(), 1_000);
        ad.reasoning = trim(match.reasoning(), 2_000);
        ad.matchedSkills = truncateEach(match.matchedSkills());
        ad.missingSkills = truncateEach(match.missingSkills());
        ad.scrapedAt = now;
        ad.scoredAt = now;
        return ad;
    }

    /** Column widths are finite and models are chatty; never fail an insert over a long string. */
    private static String trim(String value, int maxLength) {
        if (value == null) {
            return null;
        }
        String stripped = value.strip();
        return stripped.length() <= maxLength ? stripped : stripped.substring(0, maxLength);
    }

    private static List<String> truncateEach(List<String> values) {
        return values.stream().map(value -> trim(value, 120)).toList();
    }

    public Long getId() {
        return id;
    }

    public JobSource getSource() {
        return source;
    }

    public String getJobUrl() {
        return jobUrl;
    }

    public String getContentHash() {
        return contentHash;
    }

    public String getVectorId() {
        return vectorId;
    }

    public String getTitle() {
        return title;
    }

    public String getCompany() {
        return company;
    }

    public String getLocation() {
        return location;
    }

    public String getEmploymentType() {
        return employmentType;
    }

    public String getSeniority() {
        return seniority;
    }

    public String getRemotePolicy() {
        return remotePolicy;
    }

    public Integer getYearsExperienceRequired() {
        return yearsExperienceRequired;
    }

    public int getMatchScore() {
        return matchScore;
    }

    public MatchCategory getCategory() {
        return category;
    }

    public String getSummary() {
        return summary;
    }

    public String getReasoning() {
        return reasoning;
    }

    public List<String> getMatchedSkills() {
        return matchedSkills;
    }

    public List<String> getMissingSkills() {
        return missingSkills;
    }

    public Instant getScrapedAt() {
        return scrapedAt;
    }

    public Instant getScoredAt() {
        return scoredAt;
    }

    // Setters for persistence
    public void setSource(JobSource source) {
        this.source = source;
    }

    public void setJobUrl(String jobUrl) {
        this.jobUrl = jobUrl;
    }

    public void setContentHash(String contentHash) {
        this.contentHash = contentHash;
    }

    public void setVectorId(String vectorId) {
        this.vectorId = vectorId;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public void setCompany(String company) {
        this.company = company;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public void setEmploymentType(String employmentType) {
        this.employmentType = employmentType;
    }

    public void setSeniority(String seniority) {
        this.seniority = seniority;
    }

    public void setRemotePolicy(String remotePolicy) {
        this.remotePolicy = remotePolicy;
    }

    public void setYearsExperienceRequired(Integer yearsExperienceRequired) {
        this.yearsExperienceRequired = yearsExperienceRequired;
    }

    public void setMatchScore(int matchScore) {
        this.matchScore = matchScore;
    }

    public void setCategory(MatchCategory category) {
        this.category = category;
    }

    public void setSummary(String summary) {
        this.summary = summary;
    }

    public void setReasoning(String reasoning) {
        this.reasoning = reasoning;
    }

    public void setMatchedSkills(List<String> matchedSkills) {
        this.matchedSkills = matchedSkills;
    }

    public void setMissingSkills(List<String> missingSkills) {
        this.missingSkills = missingSkills;
    }

    public void setScrapedAt(Instant scrapedAt) {
        this.scrapedAt = scrapedAt;
    }

    public void setScoredAt(Instant scoredAt) {
        this.scoredAt = scoredAt;
    }
}
