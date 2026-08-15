package com.example.taper.model.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "resume_keyword", uniqueConstraints = @UniqueConstraint(columnNames = {"resume_id", "keyword"}))
public class ResumeKeyword {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "resume_id")
    private Resume resume;
    @Column(nullable = false, length = 120)
    private String keyword;
    @Column(nullable = false, length = 30)
    private String category;

    protected ResumeKeyword() {}
    public ResumeKeyword(Resume resume, String keyword, String category) {
        this.resume = resume; this.keyword = keyword; this.category = category;
    }
    public Long getId() { return id; }
    public Resume getResume() { return resume; }
    public String getKeyword() { return keyword; }
    public String getCategory() { return category; }
}
