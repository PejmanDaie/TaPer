# Quick Reference: Scraping + Vector DB

## What You Can Do Now

### 1. Scrape & Save Jobs
```bash
POST /api/job-sources/scrape-all
```
✅ Discovers job URLs  
✅ Scrapes each job  
✅ Scores with AI  
✅ **Saves to database**  
✅ **Stores in vector DB**  
✅ **Deduplicates by content**

### 2. Search Similar Jobs
```bash
GET /api/scraping/search/similar?query=java%20backend&topK=10
```
Find jobs semantically similar to:
- Specific keywords
- Job descriptions
- Your ideal role

### 3. View Saved Jobs
```bash
GET /api/scraping/results?size=20&sortBy=matchScore
```
All scraped and scored jobs, persisted and queryable

## Key Implementation Details

### Deduplication
| Scenario | Result |
|----------|--------|
| Same job, different URL | Content hash collision → Stored once |
| Same URL, new content | Update existing record |
| Completely new job | Create + embed + store |

### What Changed

**New Services:**
- `VectorStoreService` - Embedding & vector DB
- `JobPersistenceService` - Save + dedup logic

**Enhanced Services:**
- `JobHuntService` - Now has `scrapeAndPersist()`
- `ScrapingSchedulerService` - Persists automatically
- `ScrapingFacadeService` - Added vector search

**New Endpoints:**
- `GET /api/scraping/search/similar`
- `POST /api/scraping/search/by-description`

### Data Flow

```
1. discoverJobUrls()
   ↓
2. scrapeAll() 
   ↓
3. matchAll() (LLM scores each)
   ↓
4. saveJobAds() (NEW!)
   ├─ Check content hash (dedup)
   ├─ Save to PostgreSQL
   ├─ Embed with OpenAI
   ├─ Store in vector DB
   └─ Update vectorId
   ↓
5. Results persisted & searchable
```

## Testing

### Test 1: Basic Scraping
```bash
# Trigger
curl -X POST http://localhost:8080/api/job-sources/scrape-all

# Wait 10 seconds...

# Check results
curl http://localhost:8080/api/scraping/results?size=5
```
Should return saved jobs with matchScore and vectorId

### Test 2: Vector Search
```bash
curl "http://localhost:8080/api/scraping/search/similar?query=backend&topK=5"
```
Should return semantically similar jobs

### Test 3: Deduplication
1. Create same job posting with 2 different URLs
2. Run scrape
3. Database should have only 1 record (same contentHash)

## Configuration Checklist

- [ ] PostgreSQL running on localhost:25432
- [ ] PGVector extension installed: `CREATE EXTENSION vector;`
- [ ] OPENAI_API_KEY environment variable set
- [ ] spring.datasource.url configured
- [ ] spring.jpa.hibernate.ddl-auto=update in properties
- [ ] Project compiles: `mvn clean compile`

## Troubleshooting

| Problem | Check |
|---------|-------|
| Jobs not saved | Logs: "Persisted X job ads" |
| Vector search empty | Jobs must exist first (check /results) |
| Duplicate jobs in DB | content hash logic or constraints |
| Slow search | PGVector index exists? |
| Embedding fails | OPENAI_API_KEY set? |

## Files Changed

### New (2)
- `VectorStoreService.java` (136 lines)
- `JobPersistenceService.java` (240 lines)

### Modified (5)
- `JobAd.java` (+75 setters)
- `JobHuntService.java` (+40 lines: scrapeAndPersist)
- `ScrapingSchedulerService.java` (1 line change)
- `ScrapingFacadeService.java` (+40 lines: findSimilarJobs)
- `ScraperController.java` (+15 lines: 2 endpoints)

## Documentation

For detailed information, see:
- `SCRAPING_VECTOR_DB_IMPLEMENTATION.md` - Full guide
- `API_DOCUMENTATION.md` - All endpoints
- `QUICK_START.md` - Setup & examples

## Next Steps

1. ✅ Code is compiled and ready
2. Run `/api/job-sources/scrape-all` to test persistence
3. Try `/api/scraping/search/similar?query=...` for semantic search
4. Monitor logs for "Persisted X new/updated job ads"

---

**Ready to use!** 🚀
