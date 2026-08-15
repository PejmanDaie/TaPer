# TaPer API and operational setup

Base URL: `http://localhost:8080`. All resume and scraper APIs require either the web session or HTTP Basic authentication.

## Store a text/LaTeX base resume

`POST /api/resume`

```json
{
  "name": "Primary backend resume",
  "fileName": "base_resume.tex",
  "text": "Full plain-text resume used for keywords and fallback generation",
  "latex": "\\documentclass{article} ... \\end{document}",
  "makeDefault": true
}
```

This saves the base resume and refreshes `resume_keyword` in one transaction.

## Upload a base resume

`POST /api/resume/upload` as `multipart/form-data` with `file` (`.doc`/`.docx`) and optional `name`. Text is extracted and keywords are stored automatically.

## Keywords

`GET /api/resume/{resumeId}/keywords`

## Tailor without a stored job

`POST /api/resume/{resumeId}/tailored`

```json
{"jobDescription":"Complete target job description"}
```

The response contains the tailored-result ID and LaTeX. The base resume is not modified. Download its PDF from `GET /api/resume/tailored/{tailoredId}/download/pdf`.

The legacy `POST /api/resume/{resumeId}/tailor` remains for compatibility but mutates the Word resume; new integrations should use `/tailored`.

## Job pipeline

Job sources represent liked/saved-job listing URLs. `JobHuntService.scrapeAndPersist` discovers detail links, scrapes them, asks the primary GPT model for structured extraction/refined scoring, stores the job document in PGVector, performs deterministic matching against the default resume's database keywords, and persists both stages in `job_score`.

`job_score.local_keyword_score` is deterministic. `refined_score` is the structured recruiter/LLM score. `combined_score = 35% local + 65% refined`. The vector ID is stored on `job_ad` for semantic retrieval and deduplication.

## Model configuration

Both GPT and Gemini starters are available. GPT is explicitly primary to avoid ambiguous Spring wiring. Gemini is available for a future qualified fallback/second-review client; the persistence and tailoring contracts are provider-neutral.

## Security

Never commit keys. If a key has ever appeared in repository history, revoke/rotate it. Production should replace `ddl-auto=update`, use TLS, protect downloads by ownership, and move PDF generation to a sandboxed TeX worker when exact LaTeX rendering is required.
