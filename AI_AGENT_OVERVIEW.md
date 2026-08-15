Project overview — AI-assisted job scraping & resume tailoring

Goal
- Automatically scrape job openings from "likes" records, locally score/match jobs to a base resume, store embeddings/scores, and generate tailored resumes (LaTeX+PDF) per job using LLMs (GPT/Gemini).

High-level flow
1. Input: "likes" DB contains job-list identifiers/URLs.
2. Scraper service: expands likes -> canonical job records (title, company, full JD, url, raw_html).
3. Local matcher: quick keyword-based scoring using resume and abilities keywords (stored in DB).
4. Vector pipeline: produce embeddings for JD and store into vector DB; run refined similarity scoring.
5. Tailor service: fetch base resume, call LLM to tailor and produce LaTeX; render PDF; store LaTeX+PDF in DB.
6. APIs/worker queues orchestrate tasks; results persisted to job_scores and tailored_resumes.

Design goals
- Modularity: single responsibility services, strong reuse (vectorizer used by scorer & tailor), shared storage interfaces.
- Idempotence: retried jobs should not duplicate entries; use canonical job_id.
- Auditability: keep raw JD, scrape timestamps, LLM prompts, and outputs.

See AI_AGENT_DATA_MODEL.md for schemas and AI_AGENT_SERVICES.md for service contracts.