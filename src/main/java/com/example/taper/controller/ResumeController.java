package com.example.taper.controller;

import com.example.taper.model.dto.ApiResponseDTO;
import com.example.taper.model.dto.ResumeDTO;
import com.example.taper.model.dto.ResumeTailorRequestDTO;
import com.example.taper.service.ResumeFacadeService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/resume")
public class ResumeController {

    private static final Logger log = LoggerFactory.getLogger(ResumeController.class);

    private final ResumeFacadeService resumeFacadeService;

    public ResumeController(ResumeFacadeService resumeFacadeService) {
        this.resumeFacadeService = resumeFacadeService;
    }

    @PostMapping("/upload")
    public ResponseEntity<ApiResponseDTO<ResumeDTO>> uploadResume(
            @RequestParam("file") MultipartFile file,
            @RequestParam(required = false) String name) {
        ApiResponseDTO<ResumeDTO> response = resumeFacadeService.uploadResume(file, name);
        return "success".equals(response.status())
                ? ResponseEntity.status(HttpStatus.CREATED).body(response)
                : ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
    }

    @PostMapping("/{resumeId}/tailor")
    public ResponseEntity<ApiResponseDTO<ResumeDTO>> tailorResume(
            @PathVariable Long resumeId,
            @RequestBody ResumeTailorRequestDTO request) {
        ApiResponseDTO<ResumeDTO> response = resumeFacadeService.tailorResume(resumeId, request.jobDescription());
        return "success".equals(response.status())
                ? ResponseEntity.ok(response)
                : ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
    }

    @GetMapping("/{resumeId}")
    public ResponseEntity<ApiResponseDTO<ResumeDTO>> getResume(@PathVariable Long resumeId) {
        ApiResponseDTO<ResumeDTO> response = resumeFacadeService.getResume(resumeId);
        return "success".equals(response.status())
                ? ResponseEntity.ok(response)
                : ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
    }

    @GetMapping
    public ResponseEntity<ApiResponseDTO<List<ResumeDTO>>> getAllResumes() {
        ApiResponseDTO<List<ResumeDTO>> response = resumeFacadeService.getAllResumes();
        return ResponseEntity.ok(response);
    }

    @PostMapping("/{resumeId}/set-default")
    public ResponseEntity<ApiResponseDTO<ResumeDTO>> setDefault(@PathVariable Long resumeId) {
        ApiResponseDTO<ResumeDTO> response = resumeFacadeService.setDefault(resumeId);
        return "success".equals(response.status())
                ? ResponseEntity.ok(response)
                : ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
    }

    @DeleteMapping("/{resumeId}")
    public ResponseEntity<ApiResponseDTO<Void>> deleteResume(@PathVariable Long resumeId) {
        ApiResponseDTO<Void> response = resumeFacadeService.deleteResume(resumeId);
        return "success".equals(response.status())
                ? ResponseEntity.noContent().build()
                : ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
    }

    @GetMapping("/{resumeId}/download/word")
    public ResponseEntity<?> downloadWord(@PathVariable Long resumeId) {
        ApiResponseDTO<byte[]> response = resumeFacadeService.downloadWord(resumeId);
        if ("success".equals(response.status())) {
            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"resume.docx\"")
                    .contentType(MediaType.valueOf("application/vnd.openxmlformats-officedocument.wordprocessingml.document"))
                    .body(response.data());
        }
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
    }

    @GetMapping("/{resumeId}/download/pdf")
    public ResponseEntity<?> downloadPdf(@PathVariable Long resumeId) {
        ApiResponseDTO<byte[]> response = resumeFacadeService.downloadPdf(resumeId);
        if ("success".equals(response.status())) {
            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"resume.pdf\"")
                    .contentType(MediaType.APPLICATION_PDF)
                    .body(response.data());
        }
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
    }
}
