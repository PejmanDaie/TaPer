package com.example.taper.model.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "tailored_resume")
public class TailoredResume {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) private Resume baseResume;
    @ManyToOne(fetch = FetchType.LAZY) private JobAd jobAd;
    @Lob @Column(nullable = false, columnDefinition = "TEXT") private String jobDescription;
    @Lob @Column(nullable = false, columnDefinition = "TEXT") private String latexContent;
    @Lob private byte[] pdfContent;
    @Column(length = 80) private String model;
    @Column(nullable = false) private Instant createdAt;

    protected TailoredResume() {}
    public TailoredResume(Resume baseResume, String jobDescription, String latexContent, byte[] pdfContent, String model) {
        this.baseResume=baseResume; this.jobDescription=jobDescription; this.latexContent=latexContent;
        this.pdfContent=pdfContent; this.model=model; this.createdAt=Instant.now();
    }
    public Long getId(){return id;} public Resume getBaseResume(){return baseResume;}
    public JobAd getJobAd(){return jobAd;} public void setJobAd(JobAd jobAd){this.jobAd=jobAd;}
    public String getJobDescription(){return jobDescription;} public String getLatexContent(){return latexContent;}
    public byte[] getPdfContent(){return pdfContent;} public String getModel(){return model;} public Instant getCreatedAt(){return createdAt;}
}
