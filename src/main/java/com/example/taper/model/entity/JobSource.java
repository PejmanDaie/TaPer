package com.example.taper.model.entity;

import com.example.taper.model.JobSourceType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.Arrays;
import java.util.List;

/**
 * A website to harvest jobs from. Rows are managed at runtime (Spring Data REST exposes them
 * under {@code /api/jobSources}), so adding a board never requires a code change.
 */
@Entity
@Table(name = "job_source")
public class JobSource {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 120)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private JobSourceType type = JobSourceType.GENERIC_LISTING;

    private boolean enabled = false;

    /**
     * For {@link JobSourceType#GENERIC_LISTING} the search/listing page. For
     * {@link JobSourceType#LINKEDIN_JOB_URLS} a newline- or comma-separated list of job URLs.
     * Unused for {@link JobSourceType#LINKEDIN_GUEST_SEARCH}, which is built from
     * {@link #keywords} and {@link #location}.
     */
    @Column(length = 8000)
    private String listingUrl;

    /** CSS selector for result links on a listing page; blank auto-detects job-looking links. */
    @Column(length = 500)
    private String linkSelector;

    @Column(length = 300)
    private String keywords;

    @Column(length = 200)
    private String location;

    /** Hard cap on jobs taken from this source per run — the main cost control. */
    private int maxJobsPerRun = 25;

    /** Minimum gap between two requests to this host. */
    private long minDelayMillis = 1_500;

    /**
     * Honour the site's robots.txt. Default true. Turning it off is a deliberate choice for a
     * single source (see {@link JobSourceType#LINKEDIN_GUEST_SEARCH}) and is logged on every run.
     */
    private boolean respectRobots = true;

    private Instant lastRunAt;

    @Column(length = 2000)
    private String notes;

    /** Explicit URLs configured on this source, for the LinkedIn URL-list strategy. */
    public List<String> configuredUrls() {
        if (listingUrl == null || listingUrl.isBlank()) {
            return List.of();
        }
        return Arrays.stream(listingUrl.split("[,\\r\\n]+"))
                .map(String::strip)
                .filter(url -> !url.isBlank())
                .toList();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public JobSourceType getType() {
        return type;
    }

    public void setType(JobSourceType type) {
        this.type = type;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public String getListingUrl() {
        return listingUrl;
    }

    public void setListingUrl(String listingUrl) {
        this.listingUrl = listingUrl;
    }

    public String getLinkSelector() {
        return linkSelector;
    }

    public void setLinkSelector(String linkSelector) {
        this.linkSelector = linkSelector;
    }

    public String getKeywords() {
        return keywords;
    }

    public void setKeywords(String keywords) {
        this.keywords = keywords;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public int getMaxJobsPerRun() {
        return maxJobsPerRun;
    }

    public void setMaxJobsPerRun(int maxJobsPerRun) {
        this.maxJobsPerRun = maxJobsPerRun;
    }

    public long getMinDelayMillis() {
        return minDelayMillis;
    }

    public void setMinDelayMillis(long minDelayMillis) {
        this.minDelayMillis = minDelayMillis;
    }

    public boolean isRespectRobots() {
        return respectRobots;
    }

    public void setRespectRobots(boolean respectRobots) {
        this.respectRobots = respectRobots;
    }

    public Instant getLastRunAt() {
        return lastRunAt;
    }

    public void setLastRunAt(Instant lastRunAt) {
        this.lastRunAt = lastRunAt;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }
}
