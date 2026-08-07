package com.example.taper.service;

import com.example.taper.model.JobSourceType;
import com.example.taper.model.dto.ApiResponseDTO;
import com.example.taper.model.dto.JobSourceDTO;
import com.example.taper.model.entity.JobSource;
import com.example.taper.repository.JobSourceRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.util.List;

@Service
public class JobSourceFacadeService {

    private static final Logger log = LoggerFactory.getLogger(JobSourceFacadeService.class);

    private final JobSourceRepository jobSourceRepository;
    private final ScrapingSchedulerService scrapingSchedulerService;
    private final EntityToDtoConverterService converterService;

    public JobSourceFacadeService(JobSourceRepository jobSourceRepository,
                                  ScrapingSchedulerService scrapingSchedulerService,
                                  EntityToDtoConverterService converterService) {
        this.jobSourceRepository = jobSourceRepository;
        this.scrapingSchedulerService = scrapingSchedulerService;
        this.converterService = converterService;
    }

    public List<JobSourceDTO> getAllSources() {
        return jobSourceRepository.findAll().stream()
                .map(converterService::toJobSourceDTO)
                .toList();
    }

    public List<JobSourceDTO> getEnabledSources() {
        return jobSourceRepository.findByEnabledTrue().stream()
                .map(converterService::toJobSourceDTO)
                .toList();
    }

    public ApiResponseDTO<JobSourceDTO> getSource(Long id) {
        return jobSourceRepository.findById(id)
                .map(source -> ApiResponseDTO.success(converterService.toJobSourceDTO(source)))
                .orElse(ApiResponseDTO.error("Source not found"));
    }

    @Transactional
    public ApiResponseDTO<JobSourceDTO> addSource(JobSourceDTO sourceDTO) {
        try {
            JobSource source = new JobSource();
            source.setName(sourceDTO.name());
            source.setType(JobSourceType.valueOf(sourceDTO.type()));
            source.setEnabled(sourceDTO.enabled());
            source.setListingUrl(sourceDTO.listingUrl());
            source.setLinkSelector(sourceDTO.linkSelector());
            source.setKeywords(sourceDTO.keywords());
            source.setLocation(sourceDTO.location());
            source.setMaxJobsPerRun(sourceDTO.maxJobsPerRun());
            source.setMinDelayMillis(sourceDTO.minDelayMillis());
            source.setRespectRobots(sourceDTO.respectRobots());
            source.setNotes(sourceDTO.notes());

            JobSource saved = jobSourceRepository.save(source);
            log.info("Added new job source: {} ({})", saved.getName(), saved.getId());
            return ApiResponseDTO.success(converterService.toJobSourceDTO(saved), "Source created successfully");
        } catch (Exception e) {
            log.error("Error adding source", e);
            return ApiResponseDTO.error("Failed to create source: " + e.getMessage());
        }
    }

    @Transactional
    public ApiResponseDTO<JobSourceDTO> updateSource(Long id, JobSourceDTO sourceDTO) {
        try {
            var optionalSource = jobSourceRepository.findById(id);
            if (optionalSource.isEmpty()) {
                return ApiResponseDTO.error("Source not found");
            }
            
            JobSource source = optionalSource.get();
            source.setName(sourceDTO.name());
            source.setType(JobSourceType.valueOf(sourceDTO.type()));
            source.setEnabled(sourceDTO.enabled());
            source.setListingUrl(sourceDTO.listingUrl());
            source.setLinkSelector(sourceDTO.linkSelector());
            source.setKeywords(sourceDTO.keywords());
            source.setLocation(sourceDTO.location());
            source.setMaxJobsPerRun(sourceDTO.maxJobsPerRun());
            source.setMinDelayMillis(sourceDTO.minDelayMillis());
            source.setRespectRobots(sourceDTO.respectRobots());
            source.setNotes(sourceDTO.notes());

            JobSource updated = jobSourceRepository.save(source);
            log.info("Updated job source: {}", updated.getName());
            return ApiResponseDTO.success(converterService.toJobSourceDTO(updated), "Source updated successfully");
        } catch (Exception e) {
            log.error("Error updating source", e);
            return ApiResponseDTO.error("Failed to update source: " + e.getMessage());
        }
    }

    @Transactional
    public ApiResponseDTO<Void> deleteSource(Long id) {
        if (jobSourceRepository.existsById(id)) {
            jobSourceRepository.deleteById(id);
            log.info("Deleted job source: {}", id);
            return ApiResponseDTO.success(null, "Source deleted successfully");
        }
        return ApiResponseDTO.error("Source not found");
    }

    public ApiResponseDTO<Void> scrapeSourceNow(Long id) {
        try {
            scrapingSchedulerService.scrapeSourceNow(id);
            log.info("Triggered scraping for source: {}", id);
            return ApiResponseDTO.success(null, "Scraping started");
        } catch (IOException e) {
            log.error("Error scraping source {}", id, e);
            return ApiResponseDTO.error("Scraping failed: " + e.getMessage());
        }
    }

    public ApiResponseDTO<Void> scrapeAllNow() {
        scrapingSchedulerService.scrapeAllEnabledSources();
        log.info("Triggered scraping for all sources");
        return ApiResponseDTO.success(null, "Scraping all enabled sources started");
    }
}
