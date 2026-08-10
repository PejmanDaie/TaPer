# Job Scraping with Vector DB Integration

## Overview

The TaPer project now includes a complete end-to-end job scraping workflow that:

1. **Discovers** job listing URLs from enabled job sources
2. **Scrapes** each job page to extract raw content
3. **Matches** jobs against your candidate profile using AI/LLM
4. **Scores** jobs based on fit (0-100)
5. **Persists** all job data to PostgreSQL relational DB
6. **Indexes** jobs in vector store (PGVector) for semantic similarity search
7. **Deduplicates** by content hash to avoid storing identical jobs from different URLs

## Architecture

### Key Components

#### 1. **VectorStoreService** (NEW)
Located: `src/main/java/com/example/taper/service/VectorStoreService.java`

Manages job storage in the vector store:
- `storeJobAd(JobAd)` - Embeds and stores a job in the vector DB
- `findSimilarJobs(query, topK)` - Semantic similarity search
- `deleteJobAd(contentHash)` - Removes a job from vector store

**How it works:**
- Combines job title, company, location, skills, and summary into searchable text
- Uses OpenAI embeddings (via Spring AI) to create semantic vectors
- Stores vectors in PostgreSQL using PGVector extension
- Uses content hash as stable document ID for deduplication

#### 2. **JobPersistenceService** (NEW)
Located: `src/main/java/com/example/taper/service/JobPersistenceService.java`

Handles database persistence and deduplication:
- `saveJobAd(source, posting, matchResult)` - Saves one job with dedup
- `saveJobAds(source, postings, matchResults)` - Batch save
- `deleteJobAd(jobAdId)` - Deletes from both DB and vector store

**Deduplication Strategy:**
- Computes SHA-256 hash of normalized job description
- Checks if content hash already exists → skips storage
- Checks if URL already exists → updates with new content
- Prevents duplicate effort and API calls

#### 3. **Updated JobHuntService**
Located: `src/main/java/com/example/taper/service/JobHuntService.java`

New workflow method:
- `scrapeAndPersist(source)` - Full pipeline: discover → scrape → match → persist

**Replaces:** `analyseListing()` is still available for read-only scoring

#### 4. **Updated ScrapingSchedulerService**
Integrated persistence into scheduled and manual scraping:
- Calls `jobHuntService.scrapeAndPersist()` instead of just analyzing
- Saves all discovered and scored jobs to DB + vector store
- Updates `source.lastRunAt` timestamp

#### 5. **New Vector Search Endpoints**
Added to `ScraperController`:

```
GET /api/scraping/search/similar?query=java+backend&topK=10
POST /api/scraping/search/by-description
```

**Response:** List of JobAdDTO objects sorted by semantic relevance

### Database Schema Changes

**JobAd Entity** - New fields:
- `vectorId: String` - Reference to document in vector store (now populated!)

**Note:** All relational job data remains indexed for fast filtering:
- `idx_job_ad_content_hash` - Prevents duplicate storage
- `idx_job_ad_score` - Fast score-based queries

### Vector Store Setup

The implementation uses:
- **Backend:** PostgreSQL with PGVector extension
- **Embeddings:** OpenAI (configured in `application.properties`)
- **Spring AI:** Automatic vectorization and storage

**Configuration required in `application.properties`:**
```properties
spring.ai.openai.api-key=${OPENAI_API_KEY}
spring.datasource.url=jdbc:postgresql://localhost:25432/postgres
```

## Workflow

### Manual Scraping (via API)

```bash
POST /api/job-sources/scrape-all
```

This triggers:
1. Find all enabled job sources
2. For each source (in parallel):
   - Discover job URLs from listing page
   - Scrape each job page
   - Score against candidate profile (LLM)
   - **Save to DB + vector store** (NEW!)
   - Deduplicate by content hash

**Response:** HTTP 200 with status message

### Scheduled Scraping

Configured in `application.properties`:
```properties
taper.scraping.schedule.cron=0 40 17 * * ?          # 5:40 PM daily
taper.scraping.schedule.fixed-delay-ms=3600000      # 1 hour fallback
```

Same workflow runs automatically on schedule.

### Vector Search

Find jobs similar to a query:

```bash
# By keyword/description
GET /api/scraping/search/similar?query=backend+Java+Spring&topK=5

# By full job description
POST /api/scraping/search/by-description
Content-Type: application/json

"Senior Backend Engineer: 8+ years Java/Spring Boot, PostgreSQL, Kubernetes..."
```

**Returns:** Top K jobs sorted by semantic relevance

Example response:
```json
{
  "status": "success",
  "message": "Found 5 similar jobs",
  "data": [
    {
      "id": 42,
      "jobUrl": "https://example.com/jobs/123",
      "title": "Senior Java Backend Engineer",
      "company": "TechCorp",
      "location": "Remote (EU)",
      "matchScore": 85,
      "category": "STRONG_FIT",
      "summary": "Role requires 8+ years Java, Spring Boot, PostgreSQL..."
    },
    ...
  ]
}
```

## Deduplication Logic

### Content Hash
```
normalized = description.toLowerCase()
                       .trim()
                       .replaceAll("\\s+", " ")
hash = SHA-256(normalized)
vectorId = Base64.urlEncode(hash)
```

### Duplicate Detection Flow
1. **Same content, different URL?**
   - Check `existsByContentHash(hash)`
   - If found → Skip (already stored)

2. **Same URL, different content?**
   - Check `existsByJobUrl(url)`
   - If found → Delete old vector entry, update DB record

3. **Completely new job?**
   - Create JobAd in DB
   - Store in vector DB
   - Return saved entity

## Deduplication Example

**Scenario:** Indeed and LinkedIn both post the same job from TechCorp

**Run 1 (Indeed source):**
```
URL: https://indeed.com/viewjob/123
Content: "Senior Java Engineer at TechCorp, 8+ years required..."
Hash: abc123def456
Result: NEW - stored in DB + vector store
```

**Run 2 (LinkedIn source):**
```
URL: https://linkedin.com/jobs/456
Content: "Senior Java Engineer at TechCorp, 8+ years required..."
Hash: abc123def456 (identical!)
Result: SKIP - already in DB via Indeed
```

→ **Benefit:** Avoid LLM calls, duplicate storage, and redundant scoring

## Performance Considerations

### Scraping (Per Source)
- **Parallel execution:** Virtual threads per source
- **Dedup check:** SHA-256 hash (< 1ms per job)
- **Vector storage:** One LLM embedding call per new job
- **Skip duplicates:** No embedding cost for already-seen content

### Vector Search
- **Query embedding:** Single OpenAI API call
- **Similarity search:** PGVector index lookup (milliseconds)
- **Retrieval:** Quick DB fetch for top-K results

### Example Timeline (10 new jobs)
```
Discover URLs:        200ms
Scrape pages:        2,500ms (parallel virtual threads)
Score with LLM:      8,000ms (10 × 800ms per call)
Dedup checks:           10ms (SHA-256 hashing)
DB save:                100ms (batch insert)
Vector store:         1,500ms (10 embeddings in parallel)
─────────────────────────────
Total:               ~12.3 seconds
```

## Configuration

### Enable Vector DB
Ensure in `application.properties`:
```properties
spring.ai.openai.api-key=${OPENAI_API_KEY}
spring.datasource.url=jdbc:postgresql://localhost:25432/postgres
spring.jpa.hibernate.ddl-auto=update
```

### Job Sources Configuration
Create sources via:
```bash
POST /api/job-sources
{
  "name": "Indeed Backend",
  "type": "INDEED",
  "enabled": true,
  "listingUrl": "https://indeed.com/jobs?q=backend+engineer&l=remote",
  "linkSelector": "a[href*='/viewjob/']",
  "maxJobsPerRun": 50,
  "minDelayMillis": 2000
}
```

## API Examples

### View persisted jobs
```bash
GET /api/scraping/results?page=0&size=20&sortBy=matchScore&direction=DESC
```

### Filter by score
```bash
GET /api/scraping/results/by-score?minScore=70&maxScore=100
```

### Vector similarity search
```bash
GET /api/scraping/search/similar?query=python+data+science&topK=10
```

### Job details with vector info
```bash
GET /api/scraping/results/42
```

Response includes:
- `vectorId` - ID in vector store (for debugging)
- `contentHash` - SHA-256 of description (for dedup tracking)
- Full match analysis from LLM

## Troubleshooting

### Jobs not being saved
- Check logs for `"Persisted X new/updated job ads"`
- Verify PostgreSQL is running and accessible
- Check `OPENAI_API_KEY` environment variable is set

### Vector search returns no results
- Ensure jobs have been persisted (check `/api/scraping/results`)
- Check vector store tables in PostgreSQL:
  ```sql
  SELECT * FROM vector_store;
  ```
- Verify PGVector extension is installed:
  ```sql
  CREATE EXTENSION IF NOT EXISTS vector;
  ```

### Duplicate jobs appearing
- Verify content hash calculation in logs
- Check `job_ad.contentHash` column for duplicates:
  ```sql
  SELECT contentHash, COUNT(*) FROM job_ad GROUP BY contentHash HAVING COUNT(*) > 1;
  ```

## File Summary

### New Files Created
1. `VectorStoreService.java` - Vector DB operations
2. `JobPersistenceService.java` - Job persistence + dedup

### Modified Files
1. `JobAd.java` - Added setters for persistence
2. `JobHuntService.java` - Added `scrapeAndPersist()` method
3. `ScrapingSchedulerService.java` - Integrated persistence
4. `ScrapingFacadeService.java` - Added vector search methods
5. `ScraperController.java` - Added vector search endpoints

## Next Steps / Future Enhancements

1. **Batch vector operations** - Insert embeddings in parallel
2. **Metadata filtering** - Filter vector search by location, seniority, etc.
3. **Update embeddings** - Re-embed old jobs for better relevance
4. **Export matched jobs** - Generate PDF or email of top matches
5. **Historical tracking** - Track score changes over time
6. **Custom scoring weights** - Adjust scoring algorithm via config
