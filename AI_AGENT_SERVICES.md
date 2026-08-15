Core services (single responsibility, reuse primitives)

1) scraper_service
- Input: job URL or job identifier from likes.jobs_json
- Output: canonical jobs table entry
- Notes: idempotent (use job_id = sha256(url)), store raw_description and normalized_description

2) job_orchestrator (worker/queue consumer)
- Pull likes -> for each job: enqueue scrape -> local_match -> vectorize -> score -> tailor (optional)
- Ensure deduplication and retries

3) matcher_service (fast local scoring)
- Loads abilities_keywords and specialties_keywords from DB
- Produces local_keyword_score and matched keywords list
- Keep logic simple and deterministic (tokenize, stemming/lemmatize, exact & fuzzy matches)

4) vectorizer_service
- Shared component: chunk JD/text, compute embeddings (OpenAI/Gemini), upsert into vector DB
- Returns vector refs

5) vector_db_adapter
- Abstract interface for vector operations (upsert, search, delete)
- Implementations: Pinecone/Weaviate/RedisVector/SQLite+FAISS

6) scoring_service
- Combines matcher results and vector similarity into combined_score using a weighted formula
- Stores job_scores with details (explainability)

7) resume_service (tailor)
- Input: job_id + resume_id
- Fetch base_text or base_latex, produce prompt with job_description and tailoring instructions
- Use LLM to produce tailored LaTeX. Validate LaTeX, sanitize.
- Save tailored_resumes (latex, model, prompt hash)

8) pdf_renderer
- Render LaTeX -> PDF (pdflatex, latexmk, or cloud renderer like Overleaf API or pandoc with TeX engine)
- Store PDF blob or file pointer; link in tailored_resumes.pdf_oid

9) api_gateway / admin_ui
- Endpoints to request tailoring for a job, fetch scores, download PDFs, list matched jobs.

Cross-cutting
- storage_service: unified file store (S3, local FS, DB blobs)
- audit & logging: store prompt, model, timestamp in job_scores/tailored_resumes
- rate limiting & backoff for LLMs
- reuse: vectorizer_service used by both scoring and tailoring; pdf_renderer reused across resume outputs

Implementation tips
- Keep small, testable modules. Avoid duplicate implementations: e.g., matching logic should be a library used by matcher_service and a CLI tool for running locally.
- Expose metrics for scoring thresholds and tuning.