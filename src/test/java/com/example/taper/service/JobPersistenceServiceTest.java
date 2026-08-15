package com.example.taper.service;

import com.example.taper.model.entity.JobAd;
import com.example.taper.model.entity.JobSource;
import com.example.taper.model.record.JobPosting;
import com.example.taper.model.record.MatchResult;
import com.example.taper.repository.JobAdRepository;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class JobPersistenceServiceTest {

    @Test
    void savesMatchedJobsBySourceUrlAndDropsOnlyUnmatchedPostings() {
        JobPersistenceService service = spy(new JobPersistenceService(mock(JobAdRepository.class),
                mock(VectorStoreService.class), mock(JobScoringService.class)));
        JobSource source = new JobSource();
        JobPosting failed = posting("https://example.org/failed");
        JobPosting successful = posting("https://example.org/successful");
        MatchResult result = result(successful.sourceUrl());
        JobAd savedAd = mock(JobAd.class);
        doReturn(savedAd).when(service).saveJobAd(source, successful, result);

        List<JobAd> saved = service.saveJobAds(source, List.of(failed, successful), List.of(result));

        assertThat(saved).containsExactly(savedAd);
        verify(service, never()).saveJobAd(eq(source), eq(failed), any());
        verify(service).saveJobAd(source, successful, result);
    }

    private static JobPosting posting(String url) {
        return new JobPosting("Java Engineer", "Acme", "Paris", "Java and Spring Boot", url);
    }

    private static MatchResult result(String url) {
        return new MatchResult("Java Engineer", "Acme", "Paris", "FULL_TIME", "Senior", "Hybrid",
                5, List.of("Java"), List.of(), List.of("Java"), List.of(), 80,
                "Backend role", "Strong match", url);
    }
}
