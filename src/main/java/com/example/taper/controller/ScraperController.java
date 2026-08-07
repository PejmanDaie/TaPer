package com.example.taper.controller;

import com.example.taper.model.entity.JobAd;
import com.example.taper.model.record.JobMatchReport;
import com.example.taper.repository.JobAdRepository;
import com.example.taper.service.JobHuntService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/scraping")
public class ScraperController {

    private static final Logger log = LoggerFactory.getLogger(ScraperController.class);

    private final JobHuntService jobHuntService;
    private final JobAdRepository jobAdRepository;

    public ScraperController(JobHuntService jobHuntService, JobAdRepository jobAdRepository) {
        this.jobHuntService = jobHuntService;
        this.jobAdRepository = jobAdRepository;
    }

    @PostMapping("/start")
    public ResponseEntity<Map<String, Object>> startScraping(@RequestParam String listingUrl,
                                                             @RequestParam(required = false) String linkSelector) {
        try {
            log.info("Starting scraping from listing URL: {}", listingUrl);
            JobMatchReport report = jobHuntService.analyseListing(listingUrl, linkSelector != null ? linkSelector : "");

            Map<String, Object> response = new HashMap<>();
            response.put("status", "completed");
            response.put("total_jobs_analyzed", report.total());
            response.put("matched_jobs", report.shortlist().size());
            response.put("results", report.shortlist());

            return ResponseEntity.ok(response);
        } catch (IOException e) {
            log.error("Error during scraping", e);
            Map<String, Object> error = new HashMap<>();
            error.put("status", "error");
            error.put("message", e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error);
        }
    }

    @GetMapping("/status")
    public ResponseEntity<Map<String, Object>> scrapingStatus() {
        long totalJobs = jobAdRepository.count();
        long matchedJobs = jobAdRepository.countByMatchScoreGreaterThanEqual(50);

        Map<String, Object> response = new HashMap<>();
        response.put("total_jobs_scraped", totalJobs);
        response.put("matched_jobs", matchedJobs);
        response.put("status", "running");

        return ResponseEntity.ok(response);
    }

    @GetMapping("/results")
    public ResponseEntity<Page<JobAd>> getResults(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "matchScore") String sortBy,
            @RequestParam(defaultValue = "DESC") Sort.Direction direction) {
        Sort sort = Sort.by(direction, sortBy);
        Page<JobAd> results = jobAdRepository.findAll(PageRequest.of(page, size, sort));
        return ResponseEntity.ok(results);
    }

    @GetMapping("/results/by-score")
    public ResponseEntity<List<JobAd>> getResultsByScore(
            @RequestParam(defaultValue = "50") int minScore,
            @RequestParam(defaultValue = "100") int maxScore) {
        List<JobAd> results = jobAdRepository.findByMatchScoreBetweenOrderByMatchScoreDesc(minScore, maxScore);
        return ResponseEntity.ok(results);
    }

    @GetMapping("/results/{id}")
    public ResponseEntity<JobAd> getResultDetail(@PathVariable Long id) {
        return jobAdRepository.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }
}
