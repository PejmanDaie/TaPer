# TaPer Project - New Features Documentation

## Overview
This document describes the endpoints and features of the TaPer project:
1. **Scraping & Job Hunting Endpoints** - API for managing job scraping and results
2. **Scheduled Scraping Jobs** - Periodic job scraping with configurable schedules
3. **Resume Tailoring Service** - AI-powered resume customization based on job descriptions

---

## Part 1: Scraping & Job Hunting Endpoints

### 1.1 Scraper Controller - `/api/scraping`

#### Start Scraping
**POST** `/api/scraping/start`
- **Description**: Initiates a scraping operation from a listing URL
- **Parameters**:
  - `listingUrl` (required): URL of the job listing page
  - `linkSelector` (optional): CSS selector for job links (auto-detected if not provided)
- **Response**:
  ```json
  {
    "status": "completed",
    "total_jobs_analyzed": 25,
    "matched_jobs": 5,
    "results": [...]
  }
  ```

#### Scraping Status
**GET** `/api/scraping/status`
- **Description**: Get current scraping status and statistics
- **Response**:
  ```json
  {
    "total_jobs_scraped": 150,
    "matched_jobs": 25,
    "status": "running"
  }
  ```

#### Get Results (Paginated & Sorted)
**GET** `/api/scraping/results`
- **Description**: Retrieve scraped job results with pagination and sorting
- **Query Parameters**:
  - `page` (default: 0): Page number for pagination
  - `size` (default: 20): Number of results per page
  - `sortBy` (default: "matchScore"): Field to sort by
  - `direction` (default: "DESC"): Sort direction (ASC/DESC)
- **Response**: Paginated list of JobAd objects

#### Get Results by Score Range
**GET** `/api/scraping/results/by-score`
- **Description**: Get job results filtered by matching score range
- **Query Parameters**:
  - `minScore` (default: 50): Minimum match score (0-100)
  - `maxScore` (default: 100): Maximum match score (0-100)
- **Response**: List of JobAd objects sorted by score descending

#### Get Result Details
**GET** `/api/scraping/results/{id}`
- **Description**: Retrieve detailed information for a specific job
- **Path Parameters**:
  - `id`: JobAd ID
- **Response**: JobAd object with complete details

---

### 1.2 Job Source Controller - `/api/job-sources`

#### List All Job Sources
**GET** `/api/job-sources`
- **Description**: Get all configured job sources
- **Response**: Array of JobSource objects

#### List Enabled Sources
**GET** `/api/job-sources/enabled`
- **Description**: Get only enabled job sources
- **Response**: Array of enabled JobSource objects

#### Get Source Details
**GET** `/api/job-sources/{id}`
- **Description**: Get details for a specific job source
- **Path Parameters**:
  - `id`: JobSource ID
- **Response**: JobSource object

#### Add New Source
**POST** `/api/job-sources`
- **Description**: Create a new job source
- **Request Body**:
  ```json
  {
    "name": "LinkedIn Jobs",
    "type": "GENERIC_LISTING",
    "enabled": true,
    "listingUrl": "https://example.com/jobs",
    "linkSelector": "a.job-link",
    "keywords": "Java, Spring Boot",
    "location": "Copenhagen",
    "maxJobsPerRun": 50,
    "minDelayMillis": 2000,
    "respectRobots": true,
    "notes": "Premium job board"
  }
  ```
- **Response**: Created JobSource object with ID

#### Update Source
**PUT** `/api/job-sources/{id}`
- **Description**: Update an existing job source
- **Path Parameters**:
  - `id`: JobSource ID
- **Request Body**: JobSource fields to update
- **Response**: Updated JobSource object

#### Delete Source
**DELETE** `/api/job-sources/{id}`
- **Description**: Delete a job source
- **Path Parameters**:
  - `id`: JobSource ID
- **Response**: 204 No Content

#### Scrape Source Now
**POST** `/api/job-sources/{id}/scrape-now`
- **Description**: Trigger immediate scraping of a specific source
- **Path Parameters**:
  - `id`: JobSource ID
- **Response**:
  ```json
  {
    "status": "started",
    "sourceId": 1
  }
  ```

#### Scrape All Sources
**POST** `/api/job-sources/scrape-all`
- **Description**: Trigger scraping of all enabled sources
- **Response**:
  ```json
  {
    "status": "started",
    "message": "Scraping all enabled sources"
  }
  ```

---

## Part 2: Scheduled Scraping Jobs

### Configuration
Scheduled scraping is configured via `application.properties`:

```properties
# Fixed delay (runs every 1 hour)
taper.scraping.schedule.fixed-delay-ms=3600000

# Cron schedule (runs at 8 AM, 12 PM, 6 PM daily)
taper.scraping.schedule.cron=0 0 8,12,18 * * ?

# Thread pool settings
spring.task.execution.pool.core-size=4
spring.task.execution.pool.max-size=8
spring.task.execution.pool.queue-capacity=100
```

### Features
- **Async Execution**: All scraping runs asynchronously and doesn't block the application
- **Dual Scheduling**: Supports both fixed-delay and cron-based schedules
- **Status Tracking**: Each source tracks `lastRunAt` timestamp
- **Error Handling**: Failed sources are logged but don't stop other sources from running
- **Thread Pool**: Configurable thread pool for concurrent scraping operations

### How Scheduling Works
1. The `ScrapingSchedulerService` uses Spring's `@Scheduled` annotation
2. It queries for all enabled JobSource entities
3. For each enabled source, it runs `analyseListing()` from JobHuntService
4. Results are saved to the database automatically
5. Each source's `lastRunAt` is updated after successful run

---

## Part 3: Resume Tailoring Service

### 3.1 Resume Controller - `/api/resume`

#### Upload Resume
**POST** `/api/resume/upload`
- **Description**: Upload a Word document (.docx) to be used as resume base
- **Content-Type**: multipart/form-data
- **Parameters**:
  - `file` (required): Word document file
  - `name` (optional): Custom name for the resume
- **Max File Size**: 50MB
- **Response**:
  ```json
  {
    "status": "success",
    "resumeId": 1,
    "name": "My Resume",
    "uploadedAt": "2026-08-07T10:30:00Z"
  }
  ```

#### Tailor Resume
**POST** `/api/resume/{resumeId}/tailor`
- **Description**: Tailor resume using AI based on job description
- **Path Parameters**:
  - `resumeId`: Resume ID from upload
- **Request Body**:
  ```json
  {
    "jobDescription": "We are looking for a Senior Java developer with 5+ years experience in Spring Boot and microservices..."
  }
  ```
- **Processing**:
  1. Extracts text from original Word document
  2. Sends to ChatGPT with tailoring prompt
  3. Generates new Word document with tailored content
  4. Converts to PDF for preview/download
- **Response**:
  ```json
  {
    "status": "success",
    "resumeId": 1,
    "tailoredAt": "2026-08-07T10:35:00Z",
    "message": "Resume tailored successfully"
  }
  ```

#### Download Word Format
**GET** `/api/resume/{resumeId}/download/word`
- **Description**: Download the tailored resume as Word document
- **Path Parameters**:
  - `resumeId`: Resume ID
- **Response**: .docx file download

#### Download PDF Format
**GET** `/api/resume/{resumeId}/download/pdf`
- **Description**: Download the tailored resume as PDF
- **Path Parameters**:
  - `resumeId`: Resume ID
- **Response**: .pdf file download

#### Get Resume Details
**GET** `/api/resume/{resumeId}`
- **Description**: Get resume metadata and status
- **Path Parameters**:
  - `resumeId`: Resume ID
- **Response**:
  ```json
  {
    "id": 1,
    "name": "My Resume",
    "originalFileName": "resume.docx",
    "uploadedAt": "2026-08-07T10:30:00Z",
    "tailoredAt": "2026-08-07T10:35:00Z",
    "jobDescription": "...",
    "isDefault": true
  }
  ```

#### List All Resumes
**GET** `/api/resume`
- **Description**: Get all uploaded resumes
- **Response**: Array of Resume objects sorted by upload date (newest first)

#### Set as Default
**POST** `/api/resume/{resumeId}/set-default`
- **Description**: Set a resume as the default for future tailoring
- **Path Parameters**:
  - `resumeId`: Resume ID
- **Response**:
  ```json
  {
    "status": "success",
    "message": "Resume set as default",
    "resumeId": 1
  }
  ```

#### Delete Resume
**DELETE** `/api/resume/{resumeId}`
- **Description**: Delete a resume and its associated files
- **Path Parameters**:
  - `resumeId`: Resume ID
- **Response**: 204 No Content

---

## 3.2 Resume Tailoring Service Details

### How It Works
1. **Upload**: User uploads a Word document containing their resume
2. **Extract**: System extracts text from the Word document
3. **Tailor**: ChatGPT-4o-mini is prompted to tailor the resume content:
   - Emphasizes relevant skills mentioned in job description
   - Incorporates job-specific keywords
   - Maintains professional formatting
   - Keeps original structure
4. **Generate**: Creates new Word document with tailored content
5. **Convert**: LibreOffice converts Word to PDF (fallback returns Word if unavailable)
6. **Store**: Both Word and PDF versions stored in database

### AI Prompt Template
```
You are an expert resume writer. Tailor the following resume to match the job description.

Keep the same overall structure and format. Emphasize relevant skills and experiences.
Use keywords from the job description. Make it concise and impactful.
Only modify content, keep the formatting information.

ORIGINAL RESUME:
[Resume Text]

JOB DESCRIPTION:
[Job Description]

Provide the tailored resume content only, without any explanation.
```

### Configuration
```properties
# ChatGPT model (from application.properties)
spring.ai.openai.chat.options.model=gpt-4o-mini
spring.ai.openai.chat.options.temperature=0.1

# File upload limits
spring.servlet.multipart.max-file-size=50MB
spring.servlet.multipart.max-request-size=50MB
```

---

## Database Schema

### New Tables

#### resume
| Column | Type | Notes |
|--------|------|-------|
| id | BIGINT PRIMARY KEY | Auto-generated |
| name | VARCHAR(200) NOT NULL | User-friendly name |
| original_file_name | VARCHAR(255) NOT NULL | Original filename |
| word_file_content | LONGBLOB | Tailored Word document |
| pdf_file_content | LONGBLOB | Tailored PDF document |
| notes | VARCHAR(4000) | User notes |
| job_description | VARCHAR(2000) | Job description used for tailoring |
| tailoring_prompt | VARCHAR(2000) | Actual prompt sent to AI |
| uploaded_at | TIMESTAMP | Upload timestamp |
| tailored_at | TIMESTAMP | Tailoring completion timestamp |
| is_default | BOOLEAN | Default resume flag |

### Enhanced Tables

#### job_ad
- Added methods: `countByMatchScoreGreaterThanEqual()`
- Added methods: `findByMatchScoreBetweenOrderByMatchScoreDesc()`

#### job_source
- `lastRunAt` field stores the timestamp of last successful scraping

---

## Example Usage Workflows

### Workflow 1: Scrape and View Results
```bash
# 1. Add a job source
curl -X POST http://localhost:8080/api/job-sources \
  -H "Content-Type: application/json" \
  -d '{
    "name": "Tech Jobs",
    "type": "GENERIC_LISTING",
    "enabled": true,
    "listingUrl": "https://techjobs.com/listings",
    "maxJobsPerRun": 50
  }'

# 2. Trigger scraping
curl -X POST http://localhost:8080/api/job-sources/1/scrape-now

# 3. Get results sorted by match score
curl http://localhost:8080/api/scraping/results?sortBy=matchScore&direction=DESC&size=10

# 4. Get high-match jobs only
curl http://localhost:8080/api/scraping/results/by-score?minScore=75
```

### Workflow 2: Tailor Resume for Job
```bash
# 1. Upload resume
curl -X POST http://localhost:8080/api/resume/upload \
  -F "file=@my-resume.docx" \
  -F "name=My Professional Resume"

# 2. Tailor for specific job
curl -X POST http://localhost:8080/api/resume/1/tailor \
  -H "Content-Type: application/json" \
  -d '{
    "jobDescription": "Senior Java Engineer... 5+ years Spring Boot... microservices experience..."
  }'

# 3. Download tailored PDF
curl http://localhost:8080/api/resume/1/download/pdf --output tailored_resume.pdf
```

---

## Dependencies Added

### PDF & Word Processing
```xml
<dependency>
  <groupId>org.apache.poi</groupId>
  <artifactId>poi-ooxml</artifactId>
  <version>5.2.5</version>
</dependency>
<dependency>
  <groupId>com.itextpdf</groupId>
  <artifactId>itextpdf</artifactId>
  <version>5.5.13.3</version>
</dependency>
<dependency>
  <groupId>commons-io</groupId>
  <artifactId>commons-io</artifactId>
  <version>2.15.1</version>
</dependency>
```

---

## Important Notes

### Resume Tailoring
- Requires OpenAI API key in environment: `OPENAI_API_KEY`
- Uses temperature=0.1 for consistent results
- PDF conversion requires LibreOffice CLI (if not available, returns Word format)
- Large job descriptions are truncated to maintain token limits

### Scraping
- Respects robots.txt by default (configurable per source)
- Rate limiting: minimum delay configurable per source
- Max jobs per run prevents excessive scraping
- Virtual threads enabled for better concurrency

### Scheduling
- Async execution means endpoints return immediately
- Monitor via `/api/scraping/status` endpoint
- Check `job_source.lastRunAt` to see when sources were last scraped
- Logs show detailed progress (logging level DEBUG)

---

## Error Handling

All endpoints return appropriate HTTP status codes:
- **200 OK**: Successful GET/POST/PUT operations
- **201 Created**: Successful POST creating new resource
- **204 No Content**: Successful DELETE
- **400 Bad Request**: Invalid parameters or file format
- **404 Not Found**: Resource not found
- **500 Internal Server Error**: Server-side processing error

Error responses include detailed messages:
```json
{
  "status": "error",
  "message": "Detailed error description"
}
```

---

## Future Enhancements

1. **Async Job Results**: Store scraping job IDs, return results via polling/webhooks
2. **Resume Templates**: Multiple template support with layout preservation
3. **AI Model Selection**: Support for different LLM providers
4. **Batch Tailoring**: Tailor resume for multiple jobs simultaneously
5. **Resume Versioning**: Keep version history of tailored resumes
6. **Search Integration**: Full-text search on job descriptions and match reasoning
7. **Notification System**: Email notifications when high-match jobs appear
8. **Analytics Dashboard**: Charts and reports on scraping performance
