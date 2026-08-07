package com.example.taper.service;

import com.example.taper.model.dto.ApiResponseDTO;
import com.example.taper.model.dto.ScrapingStatusDTO;
import com.example.taper.repository.JobAdRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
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
    private final EntityToDtoConverterService converterService;

    public ScrapingFacadeService(JobHuntService jobHuntService, 
                                 JobAdRepository jobAdRepository,
                                 EntityToDtoConverterService converterService) {
        this.jobHuntService = jobHuntService;
        this.jobAdRepository = jobAdRepository;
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

    public Page<com.example.taper.model.dto.JobAdDTO> getResults(Pageable pageable) {
        Page<com.example.taper.model.entity.JobAd> jobAds = jobAdRepository.findAll(pageable);
        List<com.example.taper.model.dto.JobAdDTO> dtos = jobAds.getContent().stream()
                .map(converterService::toJobAdDTO)
                .toList();
        return new PageImpl<>(dtos, pageable, jobAds.getTotalElements());
    }

    public List<com.example.taper.model.dto.JobAdDTO> getResultsByScore(int minScore, int maxScore) {
        return jobAdRepository.findByMatchScoreBetweenOrderByMatchScoreDesc(minScore, maxScore)
                .stream()
                .map(converterService::toJobAdDTO)
                .toList();
    }

    public ApiResponseDTO<com.example.taper.model.dto.JobAdDTO> getResultDetail(Long id) {
        return jobAdRepository.findById(id)
                .map(jobAd -> ApiResponseDTO.success(converterService.toJobAdDTO(jobAd)))
                .orElse(ApiResponseDTO.error("Job not found"));
    }
}
