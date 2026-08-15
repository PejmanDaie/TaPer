Suggested DB schema (SQL-ish, adjust types for chosen DB)

-- store likes (existing). If different, normalize:
CREATE TABLE likes (
  id BIGINT PRIMARY KEY,
  user_id BIGINT,
  jobs_json TEXT, -- existing blob/list of job URLs/IDs
  created_at TIMESTAMP,
  updated_at TIMESTAMP
);

-- canonical jobs extracted by scraper
CREATE TABLE jobs (
  job_id TEXT PRIMARY KEY, -- canonical id or URL hash
  source_url TEXT,
  title TEXT,
  company TEXT,
  location TEXT,
  raw_description TEXT,
  normalized_description TEXT,
  scraped_at TIMESTAMP
);

-- resume and profile data
CREATE TABLE resumes (
  resume_id UUID PRIMARY KEY,
  user_id BIGINT,
  base_latex TEXT, -- stored base LaTeX
  base_text TEXT,
  created_at TIMESTAMP,
  updated_at TIMESTAMP
);

-- keyword tables for local matching
CREATE TABLE abilities_keywords (
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  user_id BIGINT,
  keyword TEXT UNIQUE
);

CREATE TABLE specialties_keywords (
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  user_id BIGINT,
  keyword TEXT UNIQUE
);

-- embeddings & vector references
CREATE TABLE embeddings_meta (
  id TEXT PRIMARY KEY, -- e.g., job_id or resume_id + fragment
  entity_type TEXT, -- 'job'|'resume'|'fragment'
  vector_ref TEXT, -- external vector db id/reference
  created_at TIMESTAMP
);

-- scoring and audit
CREATE TABLE job_scores (
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  job_id TEXT,
  resume_id UUID,
  local_keyword_score REAL,
  vector_similarity_score REAL,
  combined_score REAL,
  scored_at TIMESTAMP,
  details JSON -- reason, matched_keywords, prompt_used
);

-- tailored resume outputs
CREATE TABLE tailored_resumes (
  id UUID PRIMARY KEY,
  job_id TEXT,
  resume_id UUID,
  latex TEXT,
  pdf_oid TEXT, -- file store reference or blob id
  ai_model TEXT,
  prompt_hash TEXT,
  generated_at TIMESTAMP
);

Notes
- Use JSON for details to keep prompts, versions, and audit trail.
- Vector DB can be external; store pointer in embeddings_meta.
- Index job_id and resume_id on job_scores and tailored_resumes for fast lookup.