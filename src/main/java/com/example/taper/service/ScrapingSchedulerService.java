package com.example.taper.service;

import com.example.taper.model.entity.JobSource;
import com.example.taper.model.record.JobMatchReport;
import com.example.taper.repository.JobSourceRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.Executors;

@Service
@EnableScheduling
public class ScrapingSchedulerService {

    private static final Logger log = LoggerFactory.getLogger(ScrapingSchedulerService.class);

    private final JobSourceRepository jobSourceRepository;
    private final JobHuntService jobHuntService;

    public ScrapingSchedulerService(JobSourceRepository jobSourceRepository, JobHuntService jobHuntService) {
        this.jobSourceRepository = jobSourceRepository;
        this.jobHuntService = jobHuntService;
    }

    @Scheduled(fixedDelayString = "${taper.scraping.schedule.fixed-delay-ms:3600000}")
    public void scheduledScraping() {
        log.info("Starting scheduled scraping job");
        scrapeAllEnabledSources();
    }

    @Scheduled(cron = "${taper.scraping.schedule.cron:0 0 8,12,18 * * ?}")
    public void scheduledScrapingByCron() {
        log.info("Starting cron-scheduled scraping job");
        scrapeAllEnabledSources();
    }

    @Async
    public void scrapeAllEnabledSources() {
        List<JobSource> enabledSources = jobSourceRepository.findByEnabledTrue();
        log.info("Found {} enabled job sources", enabledSources.size());

        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            for (JobSource source : enabledSources) {
                executor.submit(() -> {
                    try {
                        scrapeSource(source);
                    } catch (Exception e) {
                        log.error("Error scraping source {}: {}", source.getName(), e.getMessage(), e);
                    }
                });
            }
        } //
    }

    @Async
    public void scrapeSource(JobSource source) throws IOException {
        log.info("Scraping source: {} ({})", source.getName(), source.getId());

        try {
            JobMatchReport report = jobHuntService.analyseListing(
                    source.getListingUrl(),
                    source.getLinkSelector() != null ? source.getLinkSelector() : ""
            );

            source.setLastRunAt(Instant.now());
            jobSourceRepository.save(source);

            log.info("Source {} completed: {} jobs analyzed, {} matched",
                    source.getName(), report.total(), report.shortlist().size());
        } catch (IOException e) {
            log.error("Failed to scrape source {}", source.getName(), e);
            throw e;
        }
    }

    public void scrapeSourceNow(Long sourceId) throws IOException {
        JobSource source = jobSourceRepository.findById(sourceId)
                .orElseThrow(() -> new IllegalArgumentException("Source not found: " + sourceId));
        scrapeSource(source);
    }
}
