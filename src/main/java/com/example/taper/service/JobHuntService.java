package com.example.taper.service;

import com.example.taper.model.entity.JobAd;
import com.example.taper.model.entity.JobSource;
import com.example.taper.model.record.JobMatchReport;
import com.example.taper.model.record.JobPosting;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.util.Collection;
import java.util.List;

/**
 * Scrape → parse → match → persist, end to end.
 * Handles full job hunting workflow including vector DB storage.
 */
@Service
public class JobHuntService {

    private static final Logger log = LoggerFactory.getLogger(JobHuntService.class);

    private final JobScraperService scraper;
    private final JobMatchService matcher;
    private final JobPersistenceService persistenceService;

    public JobHuntService(JobScraperService scraper, JobMatchService matcher,
                          JobPersistenceService persistenceService) {
        this.scraper = scraper;
        this.matcher = matcher;
        this.persistenceService = persistenceService;
    }

    /** Scores a set of job detail URLs. */
    public JobMatchReport analyse(Collection<String> jobUrls) {
        List<JobPosting> postings = scraper.scrapeAll(jobUrls);
        log.info("Scraped {} of {} pages; scoring them now", postings.size(), jobUrls.size());
        JobMatchReport report = matcher.report(postings);
        log.info("Scored {} jobs: {} worth applying to", report.total(), report.shortlist().size());
        return report;
    }

    /**
     * Scores every job linked from a search/listing page.
     *
     * @param linkSelector CSS selector for the result links, or blank to auto-detect
     */
    public JobMatchReport analyseListing(String listingUrl, String linkSelector) throws IOException {
        return analyse(scraper.discoverJobUrls(listingUrl, linkSelector));
    }

    /**
     * Full workflow: discover → scrape → match → persist jobs with vector embeddings.
     * This is the entry point for scraping that saves results.
     *
     * @param source the job source configuration
     * @return list of persisted JobAd entities
     */
    @Transactional
    public List<JobAd> scrapeAndPersist(JobSource source) throws IOException {
        log.info("Starting scrape-and-persist workflow for source: {}", source.getName());

        // Discover job URLs from the listing page
        List<String> jobUrls = scraper.discoverJobUrls(
                source.getListingUrl(),
                source.getLinkSelector() != null ? source.getLinkSelector() : ""
        );
        log.info("Discovered {} job URLs from {}", jobUrls.size(), source.getName());

        if (jobUrls.isEmpty()) {
            log.warn("No job URLs found for source: {}", source.getName());
            return List.of();
        }

        // Scrape each job page
        List<JobPosting> postings = scraper.scrapeAll(jobUrls);
        log.info("Successfully scraped {} of {} job pages", postings.size(), jobUrls.size());

        if (postings.isEmpty()) {
            log.warn("No jobs successfully scraped from source: {}", source.getName());
            return List.of();
        }

        // Match each job with the candidate profile
        var matchResults = matcher.matchAll(postings);
        log.info("Matched {} jobs against candidate profile", matchResults.size());

        // Persist results to DB and vector store
        List<JobAd> savedAds = persistenceService.saveJobAds(source, postings, matchResults);
        log.info("Persisted {} new/updated job ads to database and vector store", savedAds.size());

        return savedAds;
    }
}
