package com.example.taper.service;

import com.example.taper.model.dto.ApiResponseDTO;
import com.example.taper.model.dto.JobAdDTO;
import com.example.taper.model.dto.ScrapingStatusDTO;
import com.example.taper.repository.JobAdRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.document.Document;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.List;

@Service
public class ScrapingFacadeService {

    private static final Logger log = LoggerFactory.getLogger(ScrapingFacadeService.class);

    private final JobHuntService jobHuntService;
    private final JobAdRepository jobAdRepository;
    private final VectorStoreService vectorStoreService;
    private final EntityToDtoConverterService converterService;

    public ScrapingFacadeService(JobHuntService jobHuntService, 
                                 JobAdRepository jobAdRepository,
                                 VectorStoreService vectorStoreService,
                                 EntityToDtoConverterService converterService) {
        this.jobHuntService = jobHuntService;
        this.jobAdRepository = jobAdRepository;
        this.vectorStoreService = vectorStoreService;
        this.converterService = converterService;
    }

    public ApiResponseDTO<ScrapingStatusDTO> getScrappingStatus() {
        long totalJobs = jobAdRepository.count();
        long matchedJobs = jobAdRepository.countByMatchScoreGreaterThanEqual(50);

        ScrapingStatusDTO status = new ScrapingStatusDTO(
                totalJobs,
                matchedJobs,
                "running"
        );
        return ApiResponseDTO.success(status, "Scraping status retrieved");
    }

    public ApiResponseDTO<Void> startScraping(String listingUrl, String linkSelector) {
        try {
            log.info("Starting scraping from listing URL: {}", listingUrl);
            jobHuntService.analyseListing(listingUrl, linkSelector != null ? linkSelector : "");
            return ApiResponseDTO.success(null, "Scraping completed successfully");
        } catch (IOException e) {
            log.error("Error during scraping", e);
            return ApiResponseDTO.error("Scraping failed: " + e.getMessage());
        }
    }

    public Page<JobAdDTO> getResults(Pageable pageable) {
        Page<com.example.taper.model.entity.JobAd> jobAds = jobAdRepository.findAll(pageable);
        List<JobAdDTO> dtos = jobAds.getContent().stream()
                .map(converterService::toJobAdDTO)
                .toList();
        return new PageImpl<>(dtos, pageable, jobAds.getTotalElements());
    }

    public List<JobAdDTO> getResultsByScore(int minScore, int maxScore) {
        return jobAdRepository.findByMatchScoreBetweenOrderByMatchScoreDesc(minScore, maxScore)
                .stream()
                .map(converterService::toJobAdDTO)
                .toList();
    }

    public ApiResponseDTO<JobAdDTO> getResultDetail(Long id) {
        return jobAdRepository.findById(id)
                .map(jobAd -> ApiResponseDTO.success(converterService.toJobAdDTO(jobAd)))
                .orElse(ApiResponseDTO.error("Job not found"));
    }

    /**
     * Find jobs similar to a query using vector similarity search.
     * @param query the search query (job description, keywords, etc.)
     * @param topK number of results to return
     * @return API response with matching job ads
     */
    public ApiResponseDTO<List<JobAdDTO>> findSimilarJobs(String query, int topK) {
        try {
            List<Document> similarDocuments = vectorStoreService.findSimilarJobs(query, topK);
            
            if (similarDocuments.isEmpty()) {
                return ApiResponseDTO.success(List.of(), "No similar jobs found");
            }

            // Extract job IDs from metadata and fetch full entities
            List<Long> jobIds = similarDocuments.stream()
                    .map(doc -> {
                        String jobIdStr = (String) doc.getMetadata().get("jobId");
                        if (jobIdStr != null) {
                            try {
                                return Long.parseLong(jobIdStr);
                            } catch (NumberFormatException e) {
                                log.warn("Invalid job ID in vector document: {}", jobIdStr);
                                return null;
                            }
                        }
                        return null;
                    })
                    .filter(id -> id != null)
                    .toList();

            List<JobAdDTO> results = jobIds.stream()
                    .mapToLong(Long::longValue)
                    .mapToObj(jobAdRepository::findById)
                    .filter(opt -> opt.isPresent())
                    .map(opt -> converterService.toJobAdDTO(opt.get()))
                    .toList();

            log.debug("Vector similarity search found {} relevant jobs for query", results.size());
            return ApiResponseDTO.success(results, "Found " + results.size() + " similar jobs");
        } catch (Exception e) {
            log.error("Error during vector similarity search", e);
            return ApiResponseDTO.error("Vector search failed: " + e.getMessage());
        }
    }
}
