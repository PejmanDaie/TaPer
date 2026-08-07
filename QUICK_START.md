# TaPer - Quick Start Guide

## Prerequisites
- Java 21+
- Maven 3.8+
- PostgreSQL 14+
- OpenAI API key (for resume tailoring)
- LibreOffice (optional, for PDF conversion)

## Setup

### 1. Environment Variables
```bash
export OPENAI_API_KEY=your-api-key-here
```

### 2. Database Setup
```bash
# Create database
createdb -U postgres -h localhost job_db

# Or with PostgreSQL CLI
psql -U postgres -h localhost -p 25432
CREATE DATABASE job_db;
```

### 3. Build Project
```bash
cd C:\Projects\TaPer
.\mvnw.cmd clean package
```

### 4. Run Application
```bash
.\mvnw.cmd spring-boot:run
```

Application starts at: `http://localhost:8080`

---

## Quick Test API Calls

### Test Scraping Endpoints

#### 1. Add a Job Source
```bash
curl -X POST http://localhost:8080/api/job-sources \
  -H "Content-Type: application/json" \
  -d '{
    "name": "Example Tech Jobs",
    "type": "GENERIC_LISTING",
    "enabled": true,
    "listingUrl": "https://example-job-board.com/jobs?q=java",
    "maxJobsPerRun": 25,
    "minDelayMillis": 2000,
    "respectRobots": true
  }'
```

#### 2. View Job Sources
```bash
curl http://localhost:8080/api/job-sources
curl http://localhost:8080/api/job-sources/enabled
```

#### 3. Trigger Scraping
```bash
# Scrape specific source (ID=1)
curl -X POST http://localhost:8080/api/job-sources/1/scrape-now

# Or scrape all enabled sources
curl -X POST http://localhost:8080/api/job-sources/scrape-all
```

#### 4. Get Scraping Results
```bash
# View status
curl http://localhost:8080/api/scraping/status

# Get paginated results (sorted by match score, descending)
curl http://localhost:8080/api/scraping/results?page=0&size=20&sortBy=matchScore&direction=DESC

# Get high-scoring matches only
curl http://localhost:8080/api/scraping/results/by-score?minScore=70&maxScore=100

# Get specific job detail
curl http://localhost:8080/api/scraping/results/1
```

---

### Test Resume Tailoring Endpoints

#### 1. Upload Resume
```bash
curl -X POST http://localhost:8080/api/resume/upload \
  -F "file=@C:\path\to\your\resume.docx" \
  -F "name=My Resume"
```

Example response:
```json
{
  "status": "success",
  "resumeId": 1,
  "name": "My Resume",
  "uploadedAt": "2026-08-07T12:30:00Z"
}
```

#### 2. Tailor Resume
```bash
curl -X POST http://localhost:8080/api/resume/1/tailor \
  -H "Content-Type: application/json" \
  -d '{
    "jobDescription": "We are seeking a Senior Java Developer with expertise in Spring Boot, microservices, and Docker. Required: 5+ years experience, PostgreSQL, REST APIs. Nice to have: Kubernetes, Kafka."
  }'
```

#### 3. Download Results
```bash
# Download as Word (.docx)
curl http://localhost:8080/api/resume/1/download/word --output tailored_resume.docx

# Download as PDF
curl http://localhost:8080/api/resume/1/download/pdf --output tailored_resume.pdf
```

#### 4. List All Resumes
```bash
curl http://localhost:8080/api/resume
```

#### 5. Set as Default
```bash
curl -X POST http://localhost:8080/api/resume/1/set-default
```

---

## Configuration Details

### application.properties Key Settings

```properties
# Database
spring.datasource.url=jdbc:postgresql://localhost:25432/postgres
spring.datasource.username=postgres
spring.datasource.password=postgres
spring.datasource.hikari.schema=job_db

# OpenAI / Spring AI
spring.ai.openai.api-key=${OPENAI_API_KEY}
spring.ai.openai.chat.options.model=gpt-4o-mini
spring.ai.openai.chat.options.temperature=0.1

# Job Scraping
taper.scraping.max-concurrent-fetches=8
taper.scraping.timeout-millis=15000

# Scheduled Scraping
# Run every 1 hour
taper.scraping.schedule.fixed-delay-ms=3600000

# Alternative: Run at 8 AM, 12 PM, 6 PM daily
taper.scraping.schedule.cron=0 0 8,12,18 * * ?

# File Upload
spring.servlet.multipart.max-file-size=50MB
spring.servlet.multipart.max-request-size=50MB
```

### Job Matching Configuration

```properties
# Match scoring
taper.matching.min-score-threshold=0.5

# Your Profile
taper.candidate.headline=Senior Java backend engineer
taper.candidate.years-of-experience=8
taper.candidate.skills=Java,Spring Boot,PostgreSQL,REST,JPA,Docker
taper.candidate.familiar-skills=Kotlin,Kubernetes,Kafka
taper.candidate.deal-breakers=Requires Danish security clearance
```

Edit `src/main/resources/profile/experience.md` to update your resume/profile.

---

## Logging

### View Application Logs
```bash
# Tail logs (on Windows PowerShell)
Get-Content -Path "logs/app.log" -Wait -Tail 50

# On Linux/Mac
tail -f logs/app.log
```

### Logging Levels
```properties
# Debug level for TaPer
logging.level.com.example.taper=DEBUG

# Less verbose for frameworks
logging.level.org.springframework=WARN
logging.level.org.springframework.ai=DEBUG
```

---

## Database Schema

### View Tables
```sql
-- Connect to job_db
psql -U postgres -d job_db -h localhost -p 25432

-- List tables
\dt

-- Check job_source table
SELECT * FROM job_source;

-- Check job_ad table (results)
SELECT id, title, company, match_score FROM job_ad ORDER BY match_score DESC;

-- Check resume table
SELECT * FROM resume;
```

---

## Common Tasks

### Schedule Custom Scraping Time
Edit `application.properties` cron expression:
```properties
# Run at 9 AM and 5 PM on weekdays
taper.scraping.schedule.cron=0 0 9,17 ? * MON-FRI
```

### Change Matching Threshold
```properties
# Only show jobs with 60% or higher match
taper.matching.min-score-threshold=0.6
```

### Limit Results Per Source
```properties
# Max 50 jobs per scraping run (cost control)
# Set per-source in API: source.maxJobsPerRun = 50
```

### Update Your Experience/Profile
1. Edit: `src/main/resources/profile/experience.md`
2. Update `application.properties`:
   ```properties
   taper.candidate.headline=Your Title
   taper.candidate.years-of-experience=10
   taper.candidate.skills=Skill1,Skill2,Skill3
   ```

---

## API Endpoints Reference

### Scraping
- `POST /api/scraping/start` - Start scraping
- `GET /api/scraping/status` - Get status
- `GET /api/scraping/results` - Get results (paginated)
- `GET /api/scraping/results/by-score` - Filter by score
- `GET /api/scraping/results/{id}` - Get job detail

### Job Sources
- `GET /api/job-sources` - List all
- `GET /api/job-sources/enabled` - List enabled
- `GET /api/job-sources/{id}` - Get one
- `POST /api/job-sources` - Create
- `PUT /api/job-sources/{id}` - Update
- `DELETE /api/job-sources/{id}` - Delete
- `POST /api/job-sources/{id}/scrape-now` - Scrape now
- `POST /api/job-sources/scrape-all` - Scrape all

### Resume
- `POST /api/resume/upload` - Upload resume
- `POST /api/resume/{id}/tailor` - Tailor resume
- `GET /api/resume/{id}` - Get resume info
- `GET /api/resume/{id}/download/word` - Download .docx
- `GET /api/resume/{id}/download/pdf` - Download .pdf
- `GET /api/resume` - List all resumes
- `POST /api/resume/{id}/set-default` - Set default
- `DELETE /api/resume/{id}` - Delete resume

---

## Troubleshooting

### Issue: Database Connection Failed
**Solution:**
```bash
# Check PostgreSQL is running
psql -U postgres -h localhost -p 25432

# Verify database exists
psql -U postgres -d job_db -h localhost -p 25432

# Update connection in application.properties
```

### Issue: OpenAI API Key Not Found
**Solution:**
```bash
# Set environment variable
set OPENAI_API_KEY=sk-...

# Or add to application.properties
spring.ai.openai.api-key=sk-...
```

### Issue: Resume Tailoring Fails
**Solution:**
- Check OpenAI API key is valid
- Ensure job description is provided
- Check file is valid .docx format
- View logs for detailed error: `logging.level.com.example.taper=DEBUG`

### Issue: Scraping No Results
**Solution:**
- Verify source URL is correct and accessible
- Check `linkSelector` CSS selector matches job links
- Verify robots.txt allows scraping (or set `respectRobots=false`)
- Increase timeout: `taper.scraping.timeout-millis=30000`

---

## Performance Tips

1. **Increase Thread Pool** for concurrent scraping:
   ```properties
   spring.task.execution.pool.core-size=8
   spring.task.execution.pool.max-size=16
   ```

2. **Add Index** on frequently queried columns:
   ```sql
   CREATE INDEX idx_job_ad_category ON job_ad(category);
   CREATE INDEX idx_job_ad_source ON job_ad(source_id);
   ```

3. **Archive Old Jobs** to keep table size manageable:
   ```sql
   DELETE FROM job_ad WHERE scraped_at < NOW() - INTERVAL '90 days';
   ```

4. **Database Connection Pool** tune:
   ```properties
   spring.datasource.hikari.maximum-pool-size=20
   spring.datasource.hikari.minimum-idle=5
   ```

---

## Support & Resources

- **Spring AI Docs**: https://docs.spring.io/spring-ai/reference/
- **Spring Boot Docs**: https://spring.io/projects/spring-boot
- **PostgreSQL Docs**: https://www.postgresql.org/docs/
- **Apache POI Docs**: https://poi.apache.org/
- **OpenAI API**: https://platform.openai.com/docs/

---
