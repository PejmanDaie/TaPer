package com.example.taper.service;

import com.example.taper.model.record.JobMatchReport;
import com.example.taper.model.record.JobPosting;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.Collection;
import java.util.List;

/**
 * Scrape → parse → match → categorise, end to end.
 */
@Service
public class JobHuntService {

    private static final Logger log = LoggerFactory.getLogger(JobHuntService.class);

    private final JobScraperService scraper;
    private final JobMatchService matcher;

    public JobHuntService(JobScraperService scraper, JobMatchService matcher) {
        this.scraper = scraper;
        this.matcher = matcher;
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
}
