package com.example.taper.controller;

import com.example.taper.model.entity.Resume;
import com.example.taper.repository.ResumeRepository;
import com.example.taper.service.ResumeTailoringService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/resume")
public class ResumeController {

    private static final Logger log = LoggerFactory.getLogger(ResumeController.class);

    private final ResumeTailoringService resumeTailoringService;
    private final ResumeRepository resumeRepository;

    public ResumeController(ResumeTailoringService resumeTailoringService, ResumeRepository resumeRepository) {
        this.resumeTailoringService = resumeTailoringService;
        this.resumeRepository = resumeRepository;
    }

    @PostMapping("/upload")
    public ResponseEntity<Map<String, Object>> uploadResume(
            @RequestParam("file") MultipartFile file,
            @RequestParam(required = false) String name) {
        try {
            String resumeName = name != null && !name.isBlank() ? name : file.getOriginalFilename();
            byte[] fileContent = file.getBytes();

            if (!isWordDocument(file.getOriginalFilename())) {
                Map<String, Object> error = new HashMap<>();
                error.put("status", "error");
                error.put("message", "Only Word documents (.docx) are supported");
                return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error);
            }

            Resume resume = resumeTailoringService.uploadResume(resumeName, file.getOriginalFilename(), fileContent);

            Map<String, Object> response = new HashMap<>();
            response.put("status", "success");
            response.put("resumeId", resume.getId());
            response.put("name", resume.getName());
            response.put("uploadedAt", resume.getUploadedAt());

            return ResponseEntity.status(HttpStatus.CREATED).body(response);
        } catch (IOException e) {
            log.error("Error uploading resume", e);
            Map<String, Object> error = new HashMap<>();
            error.put("status", "error");
            error.put("message", e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error);
        }
    }

    @PostMapping("/{resumeId}/tailor")
    public ResponseEntity<Map<String, Object>> tailorResume(
            @PathVariable Long resumeId,
            @RequestBody Map<String, String> request) {
        try {
            String jobDescription = request.get("jobDescription");
            if (jobDescription == null || jobDescription.isBlank()) {
                Map<String, Object> error = new HashMap<>();
                error.put("status", "error");
                error.put("message", "Job description is required");
                return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error);
            }

            Resume tailored = resumeTailoringService.tailorResume(resumeId, jobDescription);

            Map<String, Object> response = new HashMap<>();
            response.put("status", "success");
            response.put("resumeId", tailored.getId());
            response.put("tailoredAt", tailored.getTailoredAt());
            response.put("message", "Resume tailored successfully");

            return ResponseEntity.ok(response);
        } catch (IllegalArgumentException e) {
            log.error("Resume not found", e);
            Map<String, Object> error = new HashMap<>();
            error.put("status", "error");
            error.put("message", e.getMessage());
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(error);
        } catch (Exception e) {
            log.error("Error tailoring resume", e);
            Map<String, Object> error = new HashMap<>();
            error.put("status", "error");
            error.put("message", "Failed to tailor resume: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
        }
    }

    @GetMapping("/{resumeId}/download/word")
    public ResponseEntity<byte[]> downloadWord(@PathVariable Long resumeId) {
        try {
            Resume resume = resumeTailoringService.getResume(resumeId);
            byte[] content = resume.getWordFileContent();

            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + resume.getName() + ".docx\"")
                    .contentType(MediaType.valueOf("application/vnd.openxmlformats-officedocument.wordprocessingml.document"))
                    .body(content);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.notFound().build();
        }
    }

    @GetMapping("/{resumeId}/download/pdf")
    public ResponseEntity<byte[]> downloadPdf(@PathVariable Long resumeId) {
        try {
            Resume resume = resumeTailoringService.getResume(resumeId);
            byte[] content = resume.getPdfFileContent();

            if (content == null || content.length == 0) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body("PDF not yet generated. Please tailor the resume first.".getBytes());
            }

            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + resume.getName() + ".pdf\"")
                    .contentType(MediaType.APPLICATION_PDF)
                    .body(content);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.notFound().build();
        }
    }

    @GetMapping("/{resumeId}")
    public ResponseEntity<Resume> getResume(@PathVariable Long resumeId) {
        try {
            Resume resume = resumeTailoringService.getResume(resumeId);
            return ResponseEntity.ok(resume);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.notFound().build();
        }
    }

    @GetMapping
    public ResponseEntity<List<Resume>> getAllResumes() {
        List<Resume> resumes = resumeRepository.findAllByOrderByUploadedAtDesc();
        return ResponseEntity.ok(resumes);
    }

    @PostMapping("/{resumeId}/set-default")
    public ResponseEntity<Map<String, Object>> setDefault(@PathVariable Long resumeId) {
        try {
            Resume resume = resumeTailoringService.setDefault(resumeId);
            Map<String, Object> response = new HashMap<>();
            response.put("status", "success");
            response.put("message", "Resume set as default");
            response.put("resumeId", resume.getId());
            return ResponseEntity.ok(response);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.notFound().build();
        }
    }

    @DeleteMapping("/{resumeId}")
    public ResponseEntity<Void> deleteResume(@PathVariable Long resumeId) {
        try {
            resumeTailoringService.deleteResume(resumeId);
            return ResponseEntity.noContent().build();
        } catch (Exception e) {
            return ResponseEntity.notFound().build();
        }
    }

    private boolean isWordDocument(String fileName) {
        return fileName != null && (fileName.endsWith(".docx") || fileName.endsWith(".doc"));
    }
}
