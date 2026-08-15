package com.example.taper.service;

import com.example.taper.model.dto.TailoredResumeDTO;
import com.example.taper.model.entity.Resume;
import com.example.taper.model.entity.TailoredResume;
import com.example.taper.repository.ResumeRepository;
import com.example.taper.repository.TailoredResumeRepository;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TailoredResumeService {
    private static final String PROMPT = """
            Act as a brutally honest recruiter and expert resume writer for the target role. The base resume is an immutable LaTeX template. Preserve its document class, preamble, packages, custom commands, environments, section order, whitespace-sensitive commands, and layout structure exactly. Edit only human-readable resume content inside the existing structure. Do not add or remove sections, commands, environments, spacing, margins, or page-layout instructions. Never invent employers, dates, qualifications, or metrics.
            Review weak areas internally. Tailor wording to the job description using only supported facts. Return the complete compilable LaTeX document only, without markdown fences or explanation.

            BASE RESUME:
            %s

            JOB DESCRIPTION:
            %s
            """;
    private final ResumeRepository resumes;
    private final TailoredResumeRepository outputs;
    private final ChatClient chatClient;
    private final LatexPdfService pdfService;

    public TailoredResumeService(ResumeRepository resumes, TailoredResumeRepository outputs,
                                 ChatClient chatClient, LatexPdfService pdfService) {
        this.resumes = resumes;
        this.outputs = outputs;
        this.chatClient = chatClient;
        this.pdfService = pdfService;
    }

    @Transactional
    public TailoredResumeDTO tailor(Long resumeId, String jobDescription) {
        if (jobDescription == null || jobDescription.isBlank())
            throw new IllegalArgumentException("Job description is required");
        Resume base = resumes.findById(resumeId).orElseThrow(() -> new IllegalArgumentException("Resume not found: " + resumeId));
        String source = base.getBaseLatex() != null && !base.getBaseLatex().isBlank() ? base.getBaseLatex() : minimalLatex(base.getBaseText());
        String latex = chatClient.prompt().user(PROMPT.formatted(source, jobDescription)).call().content();
        latex = clean(latex);
        TailoredResume saved = outputs.save(new TailoredResume(base, jobDescription, latex, pdfService.render(latex), "openai-primary"));
        return dto(saved);
    }

    public TailoredResume get(Long id) {
        return outputs.findById(id).orElseThrow(() -> new IllegalArgumentException("Tailored resume not found: " + id));
    }

    private TailoredResumeDTO dto(TailoredResume r) {
        return new TailoredResumeDTO(r.getId(), r.getBaseResume().getId(), r.getLatexContent(), r.getPdfContent() != null, r.getModel(), r.getCreatedAt());
    }

    private String clean(String value) {
        return value == null ? "" : value.replace("```latex", "").replace("```tex", "").replace("```", "").strip();
    }

    private String minimalLatex(String text) {
        return "\\documentclass{article}\n\\usepackage[margin=0.7in]{geometry}\n\\begin{document}\n" + escape(text) + "\n\\end{document}";
    }

    private String escape(String s) {
        return (s == null ? "" : s).replace("\\", "\\textbackslash{}").replace("&", "\\&").replace("%", "\\%").replace("#", "\\#").replace("_", "\\_");
    }
}
