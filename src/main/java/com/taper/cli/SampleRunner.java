package com.taper.cli;

import com.taper.matcher.MatcherUtils;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * Small CLI to run the matcher against sample files.
 * Run with: mvn -q -DskipTests exec:java -Dexec.mainClass="com.taper.cli.SampleRunner"
 */
public class SampleRunner {
    public static void main(String[] args) throws IOException {
        Path jd = Path.of("samples/sample_job_1.html");
        Path resume = Path.of("samples/base_resume.tex");
        String jdText = Files.readString(jd);
        String resumeText = Files.readString(resume);

        List<String> specialties = List.of("Java", "Spring Boot", "Distributed Systems", "REST");

        MatcherUtils.MatchResult jdScore = MatcherUtils.scoreByKeywords(jdText, specialties, 1);
        MatcherUtils.MatchResult resumeScore = MatcherUtils.scoreByKeywords(resumeText, specialties, 0);

        System.out.println("Job -> matched: " + jdScore.getMatchedKeywords() + " score=" + jdScore.getScore());
        System.out.println("Resume -> matched: " + resumeScore.getMatchedKeywords() + " score=" + resumeScore.getScore());
    }
}
