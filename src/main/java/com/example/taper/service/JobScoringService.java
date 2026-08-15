package com.example.taper.service;

import com.example.taper.model.entity.*;
import com.example.taper.repository.*;
import com.taper.matcher.MatcherUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
public class JobScoringService {
    private final ResumeRepository resumes; private final ResumeKeywordService keywords; private final JobScoreRepository scores;
    public JobScoringService(ResumeRepository resumes, ResumeKeywordService keywords, JobScoreRepository scores) {
        this.resumes=resumes; this.keywords=keywords; this.scores=scores;
    }
    @Transactional
    public void score(JobAd ad, String rawDescription) {
        resumes.findByIsDefaultTrue().ifPresent(resume -> {
            List<String> terms = keywords.keywords(resume.getId());
            MatcherUtils.MatchResult local = MatcherUtils.scoreByKeywords(rawDescription, terms, 0);
            JobScore score = scores.findByJobAdIdAndResumeId(ad.getId(), resume.getId()).orElseGet(() -> new JobScore(ad,resume));
            score.update(local.getScore(), ad.getMatchScore()/100.0, String.join(",",local.getMatchedKeywords()));
            scores.save(score);
        });
    }
}
