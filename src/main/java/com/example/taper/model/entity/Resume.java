package com.example.taper.model.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "resume")
public class Resume {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 200)
    private String name;

    @Column(nullable = false)
    private String originalFileName;

    @Lob
    private byte[] wordFileContent;

    @Lob
    private byte[] pdfFileContent;

    @Lob
    @Column(columnDefinition = "TEXT")
    private String baseText;

    @Lob
    @Column(columnDefinition = "TEXT")
    private String baseLatex;

    @Column(length = 4000)
    private String notes;

    @Column(length = 2000)
    private String jobDescription;

    @Column(length = 2000)
    private String tailoringPrompt;

    private Instant uploadedAt;

    private Instant tailoredAt;

    private boolean isDefault = false;

    protected Resume() {
    }

    public Resume(String name, String originalFileName) {
        this.name = name;
        this.originalFileName = originalFileName;
        this.uploadedAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getOriginalFileName() {
        return originalFileName;
    }

    public void setOriginalFileName(String originalFileName) {
        this.originalFileName = originalFileName;
    }

    public byte[] getWordFileContent() {
        return wordFileContent;
    }

    public void setWordFileContent(byte[] wordFileContent) {
        this.wordFileContent = wordFileContent;
    }

    public byte[] getPdfFileContent() {
        return pdfFileContent;
    }

    public void setPdfFileContent(byte[] pdfFileContent) {
        this.pdfFileContent = pdfFileContent;
    }

    public String getBaseText() { return baseText; }
    public void setBaseText(String baseText) { this.baseText = baseText; }
    public String getBaseLatex() { return baseLatex; }
    public void setBaseLatex(String baseLatex) { this.baseLatex = baseLatex; }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public String getJobDescription() {
        return jobDescription;
    }

    public void setJobDescription(String jobDescription) {
        this.jobDescription = jobDescription;
    }

    public String getTailoringPrompt() {
        return tailoringPrompt;
    }

    public void setTailoringPrompt(String tailoringPrompt) {
        this.tailoringPrompt = tailoringPrompt;
    }

    public Instant getUploadedAt() {
        return uploadedAt;
    }

    public void setUploadedAt(Instant uploadedAt) {
        this.uploadedAt = uploadedAt;
    }

    public Instant getTailoredAt() {
        return tailoredAt;
    }

    public void setTailoredAt(Instant tailoredAt) {
        this.tailoredAt = tailoredAt;
    }

    public boolean isDefault() {
        return isDefault;
    }

    public void setDefault(boolean isDefault) {
        this.isDefault = isDefault;
    }
}
