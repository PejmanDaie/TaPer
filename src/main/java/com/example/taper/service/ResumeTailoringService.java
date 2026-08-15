package com.example.taper.service;

import com.example.taper.model.entity.Resume;
import com.example.taper.repository.ResumeRepository;
import org.apache.poi.xwpf.usermodel.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.time.Instant;

@Service
public class ResumeTailoringService {

    private static final Logger log = LoggerFactory.getLogger(ResumeTailoringService.class);

    private final ResumeRepository resumeRepository;
    private final ChatClient chatClient;
    private final WordToPdfService wordToPdfService;
    private final ResumeKeywordService keywordService;

    public ResumeTailoringService(ResumeRepository resumeRepository, ChatClient chatClient, WordToPdfService wordToPdfService,
                                  ResumeKeywordService keywordService) {
        this.resumeRepository = resumeRepository;
        this.chatClient = chatClient;
        this.wordToPdfService = wordToPdfService;
        this.keywordService = keywordService;
    }

    public Resume uploadResume(String name, String fileName, byte[] fileContent) {
        if (fileName != null && fileName.toLowerCase().endsWith(".txt")) {
            return uploadLatexText(name, fileName, fileContent);
        }
        Resume resume = new Resume(name, fileName);
        resume.setWordFileContent(fileContent);
        resume.setBaseText(extractTextFromWord(fileContent));
        Resume saved = resumeRepository.save(resume);
        keywordService.extractAndStore(saved);
        log.info("Uploaded resume: {} ({})", name, saved.getId());
        return saved;
    }

    private Resume uploadLatexText(String name, String fileName, byte[] fileContent) {
        String latex = new String(fileContent, StandardCharsets.UTF_8);
        if (latex.isBlank()) {
            throw new IllegalArgumentException("Resume file is empty");
        }
        Resume resume = new Resume(name, fileName);
        resume.setBaseText(latex);
        resume.setBaseLatex(latex);
        Resume saved = resumeRepository.save(resume);
        keywordService.extractAndStore(saved);
        log.info("Uploaded LaTeX resume text: {} ({})", name, saved.getId());
        return saved;
    }

    public Resume saveTextResume(String name, String fileName, String text, String latex, boolean makeDefault) {
        if (text == null || text.isBlank()) throw new IllegalArgumentException("Resume text is required");
        Resume resume = new Resume(name == null || name.isBlank() ? "Base resume" : name,
                fileName == null || fileName.isBlank() ? "resume.txt" : fileName);
        resume.setBaseText(text);
        resume.setBaseLatex(latex);
        resume.setDefault(makeDefault);
        if (makeDefault) resumeRepository.findByIsDefaultTrue().ifPresent(existing -> {
            existing.setDefault(false); resumeRepository.save(existing);
        });
        Resume saved = resumeRepository.save(resume);
        keywordService.extractAndStore(saved);
        return saved;
    }

    public Resume tailorResume(Long resumeId, String jobDescription) {
        Resume resume = resumeRepository.findById(resumeId)
                .orElseThrow(() -> new IllegalArgumentException("Resume not found: " + resumeId));

        String resumeText = extractTextFromWord(resume.getWordFileContent());
        String tailoredContent = generateTailoredResume(resumeText, jobDescription);
        byte[] tailoredWord = generateTailoredWordFile(resume.getWordFileContent(), tailoredContent);
        byte[] tailoredPdf = wordToPdfService.convertWordToPdf(tailoredWord);

        resume.setJobDescription(jobDescription);
        resume.setWordFileContent(tailoredWord);
        resume.setPdfFileContent(tailoredPdf);
        resume.setTailoredAt(Instant.now());

        Resume updated = resumeRepository.save(resume);
        log.info("Tailored resume {} for job description", resumeId);
        return updated;
    }

    private String extractTextFromWord(byte[] wordContent) {
        try (InputStream is = new ByteArrayInputStream(wordContent)) {
            XWPFDocument document = new XWPFDocument(is);
            StringBuilder sb = new StringBuilder();
            for (XWPFParagraph paragraph : document.getParagraphs()) {
                sb.append(paragraph.getText()).append("\n");
            }
            for (XWPFTable table : document.getTables()) {
                for (XWPFTableRow row : table.getRows()) {
                    for (XWPFTableCell cell : row.getTableCells()) {
                        sb.append(cell.getText()).append(" ");
                    }
                    sb.append("\n");
                }
            }
            return sb.toString();
        } catch (IOException e) {
            log.error("Error extracting text from Word document", e);
            throw new RuntimeException("Failed to extract text from resume", e);
        }
    }

    private String generateTailoredResume(String resumeText, String jobDescription) {
        String prompt = String.format("""
                Act as a recruiter for role. Review my resume below and highlight weak areas, overused buzzwords, and missing metrics. Be brutally honest.
                Tailor this resume to fit this specific job description. Highlight matching experience and reword sections to match the language used.
                Rephrase the experience section to highlight impact, results, and transferable skills using action verbs and quantifiable outcomes.
                Rewrite this resume to sound more results-driven, quantifiable, and compelling for role. Focus on achievements, not just duties.
                Update this resume to be fully optimized for Applicant Tracking Systems (ATS) for the role of role. Use industry-specific keywords naturally.
                        
                You are an expert resume writer. Tailor the following resume to match the job description.
                Keep the same overall structure and format. Emphasize relevant skills and experiences.
                Use keywords from the job description. Make it concise and impactful.
                Only modify content, keep the formatting information.
                
                ORIGINAL RESUME:
                %s
                
                JOB DESCRIPTION:
                %s
                
                Provide the tailored resume content only, without any explanation.""",
                resumeText, jobDescription);

        String tailored = chatClient.prompt(prompt)
                .call()
                .content();

        log.debug("Generated tailored resume content");
        return tailored;
    }

    private byte[] generateTailoredWordFile(byte[] originalWordContent, String tailoredContent) {
        try (InputStream is = new ByteArrayInputStream(originalWordContent)) {
            XWPFDocument document = new XWPFDocument(is);

            for (XWPFParagraph paragraph : document.getParagraphs()) {
                paragraph.removeRun(0);
            }

            String[] lines = tailoredContent.split("\n");
            for (String line : lines) {
                if (!line.trim().isEmpty()) {
                    document.createParagraph().createRun().setText(line.trim());
                }
            }

            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            document.write(baos);
            document.close();

            return baos.toByteArray();
        } catch (IOException e) {
            log.error("Error generating tailored Word document", e);
            throw new RuntimeException("Failed to generate tailored resume", e);
        }
    }

    public Resume getResume(Long resumeId) {
        return resumeRepository.findById(resumeId)
                .orElseThrow(() -> new IllegalArgumentException("Resume not found: " + resumeId));
    }

    public Resume setDefault(Long resumeId) {
        resumeRepository.findByIsDefaultTrue().ifPresent(r -> {
            r.setDefault(false);
            resumeRepository.save(r);
        });

        Resume resume = resumeRepository.findById(resumeId)
                .orElseThrow(() -> new IllegalArgumentException("Resume not found: " + resumeId));
        resume.setDefault(true);
        return resumeRepository.save(resume);
    }

    public void deleteResume(Long resumeId) {
        resumeRepository.deleteById(resumeId);
        log.info("Deleted resume: {}", resumeId);
    }
}
