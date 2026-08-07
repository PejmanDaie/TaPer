package com.example.taper.controller;

import com.example.taper.model.dto.ApiResponseDTO;
import com.example.taper.model.dto.JobSourceDTO;
import com.example.taper.service.JobSourceFacadeService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/job-sources")
public class JobSourceController {

    private static final Logger log = LoggerFactory.getLogger(JobSourceController.class);

    private final JobSourceFacadeService jobSourceFacadeService;

    public JobSourceController(JobSourceFacadeService jobSourceFacadeService) {
        this.jobSourceFacadeService = jobSourceFacadeService;
    }

    @GetMapping
    public ResponseEntity<ApiResponseDTO<List<JobSourceDTO>>> getAllSources() {
        List<JobSourceDTO> sources = jobSourceFacadeService.getAllSources();
        return ResponseEntity.ok(ApiResponseDTO.success(sources));
    }

    @GetMapping("/enabled")
    public ResponseEntity<ApiResponseDTO<List<JobSourceDTO>>> getEnabledSources() {
        List<JobSourceDTO> sources = jobSourceFacadeService.getEnabledSources();
        return ResponseEntity.ok(ApiResponseDTO.success(sources));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponseDTO<JobSourceDTO>> getSource(@PathVariable Long id) {
        ApiResponseDTO<JobSourceDTO> response = jobSourceFacadeService.getSource(id);
        return "success".equals(response.status()) ? ResponseEntity.ok(response)
                : ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
    }

    @PostMapping
    public ResponseEntity<ApiResponseDTO<JobSourceDTO>> addSource(@RequestBody JobSourceDTO sourceDTO) {
        ApiResponseDTO<JobSourceDTO> response = jobSourceFacadeService.addSource(sourceDTO);
        return "success".equals(response.status()) 
                ? ResponseEntity.status(HttpStatus.CREATED).body(response)
                : ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponseDTO<JobSourceDTO>> updateSource(
            @PathVariable Long id, 
            @RequestBody JobSourceDTO sourceDTO) {
        ApiResponseDTO<JobSourceDTO> response = jobSourceFacadeService.updateSource(id, sourceDTO);
        return "success".equals(response.status()) ? ResponseEntity.ok(response)
                : ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponseDTO<Void>> deleteSource(@PathVariable Long id) {
        ApiResponseDTO<Void> response = jobSourceFacadeService.deleteSource(id);
        return "success".equals(response.status()) 
                ? ResponseEntity.noContent().build()
                : ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
    }

    @PostMapping("/{id}/scrape-now")
    public ResponseEntity<ApiResponseDTO<Void>> scrapeSourceNow(@PathVariable Long id) {
        ApiResponseDTO<Void> response = jobSourceFacadeService.scrapeSourceNow(id);
        return "success".equals(response.status()) ? ResponseEntity.ok(response)
                : ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
    }

    @PostMapping("/scrape-all")
    public ResponseEntity<ApiResponseDTO<Void>> scrapeAllNow() {
        ApiResponseDTO<Void> response = jobSourceFacadeService.scrapeAllNow();
        return ResponseEntity.ok(response);
    }
}
