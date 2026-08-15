package com.example.taper.service;

import com.example.taper.model.entity.Resume;
import com.example.taper.repository.ResumeRepository;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class ResumeTailoringServiceTest {

    @Test
    void txtUploadStoresLatexExactlyAndExtractsKeywords() {
        ResumeRepository repository = mock(ResumeRepository.class);
        ResumeKeywordService keywords = mock(ResumeKeywordService.class);
        when(repository.save(any(Resume.class))).thenAnswer(invocation -> invocation.getArgument(0));
        ResumeTailoringService service = new ResumeTailoringService(repository, mock(ChatClient.class),
                mock(WordToPdfService.class), keywords);
        String latex = "\\documentclass{article}\n  \\begin{document}\nJava & Spring Boot\n\\end{document}\n";

        Resume saved = service.uploadResume("Primary", "resume.txt", latex.getBytes(StandardCharsets.UTF_8));

        assertThat(saved.getBaseLatex()).isEqualTo(latex);
        assertThat(saved.getBaseText()).isEqualTo(latex);
        assertThat(saved.getWordFileContent()).isNull();
        verify(keywords).extractAndStore(saved);
    }
}
