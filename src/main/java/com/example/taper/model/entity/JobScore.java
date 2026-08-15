package com.example.taper.model.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name="job_score", uniqueConstraints=@UniqueConstraint(columnNames={"job_ad_id","resume_id"}))
public class JobScore {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch=FetchType.LAZY, optional=false) @JoinColumn(name="job_ad_id") private JobAd jobAd;
    @ManyToOne(fetch=FetchType.LAZY, optional=false) @JoinColumn(name="resume_id") private Resume resume;
    private double localKeywordScore;
    private double refinedScore;
    private double combinedScore;
    @Column(length=2000) private String matchedKeywords;
    private Instant scoredAt;
    protected JobScore() {}
    public JobScore(JobAd jobAd, Resume resume) { this.jobAd=jobAd; this.resume=resume; }
    public void update(double local, double refined, String matched) { localKeywordScore=local; refinedScore=refined; combinedScore=(local*.35)+(refined*.65); matchedKeywords=matched; scoredAt=Instant.now(); }
    public Long getId(){return id;} public double getLocalKeywordScore(){return localKeywordScore;}
    public double getRefinedScore(){return refinedScore;} public double getCombinedScore(){return combinedScore;}
    public String getMatchedKeywords(){return matchedKeywords;} public Instant getScoredAt(){return scoredAt;}
}
