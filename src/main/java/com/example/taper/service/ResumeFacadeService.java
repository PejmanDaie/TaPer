package com.example.taper.service;

import com.example.taper.model.dto.ApiResponseDTO;
import com.example.taper.model.dto.BaseResumeRequestDTO;
import com.example.taper.model.dto.ResumeDTO;
import com.example.taper.model.entity.Resume;
import com.example.taper.repository.ResumeRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

@Service
public class ResumeFacadeService {

    private static final Logger log = LoggerFactory.getLogger(ResumeFacadeService.class);

    private final ResumeRepository resumeRepository;
    private final ResumeTailoringService tailoringService;
    private final EntityToDtoConverterService converterService;

    public ResumeFacadeService(ResumeRepository resumeRepository,
                               ResumeTailoringService tailoringService,
                               EntityToDtoConverterService converterService) {
        this.resumeRepository = resumeRepository;
        this.tailoringService = tailoringService;
        this.converterService = converterService;
    }

    @Transactional
    public ApiResponseDTO<ResumeDTO> uploadResume(MultipartFile file, String name) {
        try {
            if (!isSupportedResume(file.getOriginalFilename())) {
                return ApiResponseDTO.error("Only LaTeX text (.txt) and Word (.doc/.docx) resumes are supported");
            }

            byte[] fileContent = file.getBytes();
            String resumeName = name != null && !name.isBlank() ? name : file.getOriginalFilename();

            Resume resume = tailoringService.uploadResume(resumeName, file.getOriginalFilename(), fileContent);
            ResumeDTO dto = converterService.toResumeDTO(resume);

            log.info("Uploaded resume: {} ({})", resumeName, resume.getId());
            return ApiResponseDTO.success(dto, "Resume uploaded successfully");
        } catch (IOException e) {
            log.error("Error uploading resume", e);
            return ApiResponseDTO.error("Failed to upload resume: " + e.getMessage());
        }
    }

    @Transactional
    public ApiResponseDTO<ResumeDTO> saveBaseResume(BaseResumeRequestDTO request) {
        try {
            Resume saved = tailoringService.saveTextResume(request.name(), request.fileName(), request.text(), request.latex(), request.makeDefault());
            return ApiResponseDTO.success(converterService.toResumeDTO(saved), "Base resume and extracted keywords saved");
        } catch (IllegalArgumentException e) {
            return ApiResponseDTO.error(e.getMessage());
        }
    }

    @Transactional
    public ApiResponseDTO<ResumeDTO> tailorResume(Long resumeId, String jobDescription) {
        if (jobDescription == null || jobDescription.isBlank()) {
            return ApiResponseDTO.error("Job description is required");
        }

        try {
            Resume tailored = tailoringService.tailorResume(resumeId, jobDescription);
            ResumeDTO dto = converterService.toResumeDTO(tailored);
            log.info("Tailored resume: {}", resumeId);
            return ApiResponseDTO.success(dto, "Resume tailored successfully");
        } catch (IllegalArgumentException e) {
            return ApiResponseDTO.error("Resume not found");
        } catch (Exception e) {
            log.error("Error tailoring resume", e);
            return ApiResponseDTO.error("Failed to tailor resume: " + e.getMessage());
        }
    }

    public ApiResponseDTO<ResumeDTO> getResume(Long resumeId) {
        try {
            Resume resume = tailoringService.getResume(resumeId);
            ResumeDTO dto = converterService.toResumeDTO(resume);
            return ApiResponseDTO.success(dto);
        } catch (IllegalArgumentException e) {
            return ApiResponseDTO.error("Resume not found");
        }
    }

    public ApiResponseDTO<List<ResumeDTO>> getAllResumes() {
        List<ResumeDTO> resumes = resumeRepository.findAllByOrderByUploadedAtDesc()
                .stream()
                .map(converterService::toResumeDTO)
                .toList();
        return ApiResponseDTO.success(resumes, "Resumes retrieved");
    }

    @Transactional
    public ApiResponseDTO<ResumeDTO> setDefault(Long resumeId) {
        try {
            Resume resume = tailoringService.setDefault(resumeId);
            ResumeDTO dto = converterService.toResumeDTO(resume);
            log.info("Set resume as default: {}", resumeId);
            return ApiResponseDTO.success(dto, "Resume set as default");
        } catch (IllegalArgumentException e) {
            return ApiResponseDTO.error("Resume not found");
        }
    }

    @Transactional
    public ApiResponseDTO<Void> deleteResume(Long resumeId) {
        try {
            tailoringService.deleteResume(resumeId);
            log.info("Deleted resume: {}", resumeId);
            return ApiResponseDTO.success(null, "Resume deleted successfully");
        } catch (Exception e) {
            return ApiResponseDTO.error("Failed to delete resume: " + e.getMessage());
        }
    }

    public ApiResponseDTO<byte[]> downloadWord(Long resumeId) {
        try {
            Resume resume = tailoringService.getResume(resumeId);
            byte[] content = resume.getWordFileContent();
            if (content == null || content.length == 0) {
                return ApiResponseDTO.error("Word file not available");
            }
            return ApiResponseDTO.success(content, "Word file downloaded");
        } catch (IllegalArgumentException e) {
            return ApiResponseDTO.error("Resume not found");
        }
    }

    public ApiResponseDTO<byte[]> downloadPdf(Long resumeId) {
        try {
            Resume resume = tailoringService.getResume(resumeId);
            byte[] content = resume.getPdfFileContent();
            if (content == null || content.length == 0) {
                return ApiResponseDTO.error("PDF not yet generated. Please tailor the resume first");
            }
            return ApiResponseDTO.success(content, "PDF file downloaded");
        } catch (IllegalArgumentException e) {
            return ApiResponseDTO.error("Resume not found");
        }
    }

    private boolean isSupportedResume(String fileName) {
        if (fileName == null) return false;
        String normalized = fileName.toLowerCase();
        return normalized.endsWith(".docx") || normalized.endsWith(".doc") || normalized.endsWith(".txt");
    }
}
