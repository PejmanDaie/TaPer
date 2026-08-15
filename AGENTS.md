# TaPer agent guide

Read this file first, then `AI_AGENT_OVERVIEW.md`, `AI_AGENT_DATA_MODEL.md`, and `AI_AGENT_SETUP.md`.

## Architecture rules

- Controllers only translate HTTP requests/responses. Business logic belongs in services.
- Reuse `ResumeFacadeService`, `ResumeKeywordService`, `TailoredResumeService`, `JobPersistenceService`, and `VectorStoreService`; do not create parallel upload, matching, vector, or tailoring implementations.
- A `Resume` is immutable source material for tailoring. A tailored result is a new `TailoredResume`; never overwrite the base resume.
- Every uploaded/saved resume must run `ResumeKeywordService.extractAndStore`.
- Job ingestion is: listing URL (`JobSource`) -> discovery/scrape -> LLM extraction -> relational persistence -> vector persistence -> resume-specific local/refined `JobScore`.
- Never hard-code credentials. All secrets come from environment variables.
- Add tests for service behavior and run `.\mvnw.cmd test` before handoff.

## Main entry points

- Resume API: `ResumeController`
- Job-source API: `JobSourceController`
- Scraping orchestration: `JobHuntService`
- Base/tailored persistence: `Resume`, `TailoredResume`, `ResumeKeyword`
- Two-stage score audit: `JobScore`
