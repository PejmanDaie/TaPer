package com.example.taper.service;

import com.example.taper.model.entity.Resume;
import com.example.taper.model.entity.ResumeKeyword;
import com.example.taper.repository.ResumeKeywordRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;
import java.util.regex.*;

@Service
public class ResumeKeywordService {
    private static final List<String> KNOWN_SKILLS = List.of("java","kotlin","spring boot","spring","jpa","hibernate","postgresql","sql","docker","kubernetes","kafka","aws","azure","gcp","git","rest","graphql","microservices","python","javascript","typescript","react","angular","ci/cd","terraform");
    private static final Set<String> STOP = Set.of("with","from","that","this","have","using","into","your","their","years","work","worked","experience","skills","team","role","and","the","for");
    private final ResumeKeywordRepository repository;
    public ResumeKeywordService(ResumeKeywordRepository repository) { this.repository = repository; }

    @Transactional
    public List<ResumeKeyword> extractAndStore(Resume resume) {
        String text = Optional.ofNullable(resume.getBaseText()).orElse("").toLowerCase(Locale.ROOT);
        LinkedHashMap<String,String> found = new LinkedHashMap<>();
        KNOWN_SKILLS.stream().filter(s -> Pattern.compile("(?<![\\p{L}\\p{N}])" + Pattern.quote(s) + "(?![\\p{L}\\p{N}])").matcher(text).find())
                .forEach(s -> found.put(s, "SKILL"));
        Matcher words = Pattern.compile("[a-z][a-z+#./-]{3,}").matcher(text);
        Map<String,Integer> frequency = new HashMap<>();
        while (words.find()) if (!STOP.contains(words.group())) frequency.merge(words.group(), 1, Integer::sum);
        frequency.entrySet().stream().filter(e -> e.getValue() >= 2).sorted(Map.Entry.<String,Integer>comparingByValue().reversed())
                .limit(30).forEach(e -> found.putIfAbsent(e.getKey(), "SPECIALTY"));
        repository.deleteByResumeId(resume.getId());
        return repository.saveAll(found.entrySet().stream().map(e -> new ResumeKeyword(resume, e.getKey(), e.getValue())).toList());
    }

    public List<String> keywords(Long resumeId) {
        return repository.findByResumeIdOrderByKeyword(resumeId).stream().map(ResumeKeyword::getKeyword).toList();
    }
}
