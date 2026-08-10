package com.example.taper.service;

import com.example.taper.model.entity.JobAd;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Manages storage and retrieval of job descriptions from the vector store.
 * Uses PGVector for semantic similarity search of job postings.
 */
@Service
public class VectorStoreService {

    private static final Logger log = LoggerFactory.getLogger(VectorStoreService.class);

    private final VectorStore vectorStore;

    public VectorStoreService(VectorStore vectorStore) {
        this.vectorStore = vectorStore;
    }

    /**
     * Stores a job ad in the vector store for semantic search.
     * @param jobAd the job ad to store
     * @return the document ID in the vector store
     */
    public String storeJobAd(JobAd jobAd) {
        String documentContent = buildJobDocument(jobAd);
        
        // Use content hash as the stable ID so duplicates can be replaced
        Document document = new Document(documentContent);
        document.getMetadata().put("id", jobAd.getContentHash());
        
        // Store metadata for filtering and retrieval
        document.getMetadata().put("jobId", jobAd.getId().toString());
        document.getMetadata().put("jobUrl", jobAd.getJobUrl());
        document.getMetadata().put("company", jobAd.getCompany() != null ? jobAd.getCompany() : "");
        document.getMetadata().put("title", jobAd.getTitle() != null ? jobAd.getTitle() : "");
        document.getMetadata().put("location", jobAd.getLocation() != null ? jobAd.getLocation() : "");
        document.getMetadata().put("matchScore", String.valueOf(jobAd.getMatchScore()));
        document.getMetadata().put("category", jobAd.getCategory().toString());
        
        vectorStore.add(List.of(document));
        log.debug("Stored job ad {} in vector store with ID: {}", jobAd.getId(), jobAd.getContentHash());
        
        return jobAd.getContentHash();
    }

    /**
     * Finds similar jobs based on a query string using semantic similarity.
     * @param query the search query (e.g., job description, keywords)
     * @param topK number of results to return
     * @return list of similar job documents
     */
    public List<Document> findSimilarJobs(String query, int topK) {
        try {
            // Use the vectorStore's similarity search with query and topK
            // For Spring AI 2.0, we use a simpler approach
            List<Document> allDocs = vectorStore.similaritySearch(query);
            
            // Return top K results
            return allDocs.stream()
                    .limit(topK)
                    .collect(Collectors.toList());
        } catch (Exception e) {
            log.warn("Error searching vector store: {}", e.getMessage());
            return List.of();
        }
    }

    /**
     * Deletes a job ad from the vector store.
     * @param contentHash the content hash (document ID) to delete
     */
    public void deleteJobAd(String contentHash) {
        try {
            vectorStore.delete(List.of(contentHash));
            log.debug("Deleted job ad from vector store: {}", contentHash);
        } catch (Exception e) {
            log.warn("Error deleting from vector store: {}", e.getMessage());
        }
    }

    /**
     * Builds a searchable document from a job ad, combining all relevant text.
     */
    private String buildJobDocument(JobAd jobAd) {
        StringBuilder doc = new StringBuilder();
        
        if (jobAd.getTitle() != null && !jobAd.getTitle().isBlank()) {
            doc.append("Title: ").append(jobAd.getTitle()).append("\n");
        }
        
        if (jobAd.getCompany() != null && !jobAd.getCompany().isBlank()) {
            doc.append("Company: ").append(jobAd.getCompany()).append("\n");
        }
        
        if (jobAd.getLocation() != null && !jobAd.getLocation().isBlank()) {
            doc.append("Location: ").append(jobAd.getLocation()).append("\n");
        }
        
        if (jobAd.getEmploymentType() != null && !jobAd.getEmploymentType().isBlank()) {
            doc.append("Employment Type: ").append(jobAd.getEmploymentType()).append("\n");
        }
        
        if (jobAd.getSeniority() != null && !jobAd.getSeniority().isBlank()) {
            doc.append("Seniority: ").append(jobAd.getSeniority()).append("\n");
        }
        
        if (jobAd.getRemotePolicy() != null && !jobAd.getRemotePolicy().isBlank()) {
            doc.append("Remote Policy: ").append(jobAd.getRemotePolicy()).append("\n");
        }
        
        if (jobAd.getYearsExperienceRequired() != null) {
            doc.append("Years Required: ").append(jobAd.getYearsExperienceRequired()).append("\n");
        }
        
        if (jobAd.getMatchedSkills() != null && !jobAd.getMatchedSkills().isEmpty()) {
            doc.append("Matched Skills: ").append(String.join(", ", jobAd.getMatchedSkills())).append("\n");
        }
        
        if (jobAd.getMissingSkills() != null && !jobAd.getMissingSkills().isEmpty()) {
            doc.append("Missing Skills: ").append(String.join(", ", jobAd.getMissingSkills())).append("\n");
        }
        
        if (jobAd.getSummary() != null && !jobAd.getSummary().isBlank()) {
            doc.append("Summary: ").append(jobAd.getSummary()).append("\n");
        }
        
        if (jobAd.getReasoning() != null && !jobAd.getReasoning().isBlank()) {
            doc.append("Reasoning: ").append(jobAd.getReasoning()).append("\n");
        }
        
        return doc.toString();
    }
}
