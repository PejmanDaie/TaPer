package com.example.taper.controller;

import com.example.taper.model.dto.ApiResponseDTO;
import com.example.taper.model.dto.JobAdDTO;
import com.example.taper.model.dto.ScrapingStatusDTO;
import com.example.taper.service.ScrapingFacadeService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/scraping")
public class ScraperController {

    private static final Logger log = LoggerFactory.getLogger(ScraperController.class);

    private final ScrapingFacadeService scrapingFacadeService;

    public ScraperController(ScrapingFacadeService scrapingFacadeService) {
        this.scrapingFacadeService = scrapingFacadeService;
    }

    @PostMapping("/start")
    public ResponseEntity<ApiResponseDTO<Void>> startScraping(
            @RequestParam String listingUrl,
            @RequestParam(required = false) String linkSelector) {
        ApiResponseDTO<Void> response = scrapingFacadeService.startScraping(listingUrl, linkSelector);
        return "success".equals(response.status()) ? ResponseEntity.ok(response) 
                : ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
    }

    @GetMapping("/status")
    public ResponseEntity<ApiResponseDTO<ScrapingStatusDTO>> scrapingStatus() {
        ApiResponseDTO<ScrapingStatusDTO> response = scrapingFacadeService.getScrappingStatus();
        return ResponseEntity.ok(response);
    }

    @GetMapping("/results")
    public ResponseEntity<ApiResponseDTO<Page<JobAdDTO>>> getResults(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "matchScore") String sortBy,
            @RequestParam(defaultValue = "DESC") Sort.Direction direction) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(direction, sortBy));
        Page<JobAdDTO> results = scrapingFacadeService.getResults(pageable);
        return ResponseEntity.ok(ApiResponseDTO.success(results));
    }

    @GetMapping("/results/by-score")
    public ResponseEntity<ApiResponseDTO<List<JobAdDTO>>> getResultsByScore(
            @RequestParam(defaultValue = "50") int minScore,
            @RequestParam(defaultValue = "100") int maxScore) {
        List<JobAdDTO> results = scrapingFacadeService.getResultsByScore(minScore, maxScore);
        return ResponseEntity.ok(ApiResponseDTO.success(results));
    }

    @GetMapping("/results/{id}")
    public ResponseEntity<ApiResponseDTO<JobAdDTO>> getResultDetail(@PathVariable Long id) {
        ApiResponseDTO<JobAdDTO> response = scrapingFacadeService.getResultDetail(id);
        return "success".equals(response.status()) ? ResponseEntity.ok(response)
                : ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
    }

    @GetMapping("/search/similar")
    public ResponseEntity<ApiResponseDTO<List<JobAdDTO>>> findSimilarJobs(
            @RequestParam String query,
            @RequestParam(defaultValue = "10") int topK) {
        ApiResponseDTO<List<JobAdDTO>> response = scrapingFacadeService.findSimilarJobs(query, topK);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/search/by-description")
    public ResponseEntity<ApiResponseDTO<List<JobAdDTO>>> findJobsByDescription(
            @RequestBody String jobDescription,
            @RequestParam(defaultValue = "5") int topK) {
        ApiResponseDTO<List<JobAdDTO>> response = scrapingFacadeService.findSimilarJobs(jobDescription, topK);
        return ResponseEntity.ok(response);
    }
}
