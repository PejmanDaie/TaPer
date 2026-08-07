package com.example.taper.controller;

import com.example.taper.model.entity.JobSource;
import com.example.taper.repository.JobSourceRepository;
import com.example.taper.service.ScrapingSchedulerService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/job-sources")
public class JobSourceController {

    private static final Logger log = LoggerFactory.getLogger(JobSourceController.class);

    private final JobSourceRepository jobSourceRepository;
    private final ScrapingSchedulerService scrapingSchedulerService;

    public JobSourceController(JobSourceRepository jobSourceRepository, ScrapingSchedulerService scrapingSchedulerService) {
        this.jobSourceRepository = jobSourceRepository;
        this.scrapingSchedulerService = scrapingSchedulerService;
    }

    @GetMapping
    public ResponseEntity<List<JobSource>> getAllSources() {
        List<JobSource> sources = jobSourceRepository.findAll();
        return ResponseEntity.ok(sources);
    }

    @GetMapping("/enabled")
    public ResponseEntity<List<JobSource>> getEnabledSources() {
        List<JobSource> sources = jobSourceRepository.findByEnabledTrue();
        return ResponseEntity.ok(sources);
    }

    @GetMapping("/{id}")
    public ResponseEntity<JobSource> getSource(@PathVariable Long id) {
        return jobSourceRepository.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    public ResponseEntity<JobSource> addSource(@RequestBody JobSource source) {
        JobSource saved = jobSourceRepository.save(source);
        log.info("Added new job source: {} ({})", saved.getName(), saved.getId());
        return ResponseEntity.status(HttpStatus.CREATED).body(saved);
    }

    @PutMapping("/{id}")
    public ResponseEntity<JobSource> updateSource(@PathVariable Long id, @RequestBody JobSource sourceUpdate) {
        return jobSourceRepository.findById(id)
                .map(source -> {
                    source.setName(sourceUpdate.getName());
                    source.setType(sourceUpdate.getType());
                    source.setEnabled(sourceUpdate.isEnabled());
                    source.setListingUrl(sourceUpdate.getListingUrl());
                    source.setLinkSelector(sourceUpdate.getLinkSelector());
                    source.setKeywords(sourceUpdate.getKeywords());
                    source.setLocation(sourceUpdate.getLocation());
                    source.setMaxJobsPerRun(sourceUpdate.getMaxJobsPerRun());
                    source.setMinDelayMillis(sourceUpdate.getMinDelayMillis());
                    source.setRespectRobots(sourceUpdate.isRespectRobots());
                    source.setNotes(sourceUpdate.getNotes());
                    JobSource updated = jobSourceRepository.save(source);
                    log.info("Updated job source: {}", updated.getName());
                    return ResponseEntity.ok(updated);
                })
                .orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteSource(@PathVariable Long id) {
        if (jobSourceRepository.existsById(id)) {
            jobSourceRepository.deleteById(id);
            log.info("Deleted job source: {}", id);
            return ResponseEntity.noContent().build();
        }
        return ResponseEntity.notFound().build();
    }

    @PostMapping("/{id}/scrape-now")
    public ResponseEntity<Map<String, Object>> scrapeSourceNow(@PathVariable Long id) {
        try {
            scrapingSchedulerService.scrapeSourceNow(id);
            Map<String, Object> response = new HashMap<>();
            response.put("status", "started");
            response.put("sourceId", id);
            return ResponseEntity.ok(response);
        } catch (IOException e) {
            log.error("Error scraping source {}", id, e);
            Map<String, Object> error = new HashMap<>();
            error.put("status", "error");
            error.put("message", e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error);
        }
    }

    @PostMapping("/scrape-all")
    public ResponseEntity<Map<String, Object>> scrapeAllNow() {
        scrapingSchedulerService.scrapeAllEnabledSources();
        Map<String, Object> response = new HashMap<>();
        response.put("status", "started");
        response.put("message", "Scraping all enabled sources");
        return ResponseEntity.ok(response);
    }
}
