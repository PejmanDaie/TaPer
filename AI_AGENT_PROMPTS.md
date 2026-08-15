LLM prompt templates and guidance

General guidance
- Use system+user messages when calling GPT/Gemini. Store prompt templates and prompt parameters in DB or a small templating library.
- Always include: job_id, job_title, company, normalized JD, resume_text/base_latex, user_role (target role), and explicit constraints (max tokens, LaTeX output only).
- Keep a short "audit" message appended: "Return JSON: {latex: '...', changes: '...', highlights: '...'}" to make parsing deterministic.

Prompts (tailoring)

System: "You are a professional recruiter and résumé writer specializing in [industry/role]. Produce LaTeX resume content that is results-driven, ATS-optimized, and aligned to the job description. Output only valid LaTeX document fragment or valid JSON with 'latex' field."

User template:
"Act as a recruiter for [your industry/role]. Review my resume below and highlight weak areas, overused buzzwords, and missing metrics. Be brutally honest.
Tailor this resume to fit this specific job description: [JOB_DESCRIPTION]
Rephrase experience sections to highlight impact and results; use action verbs and quantifiable outcomes. Optimize for ATS for role [TARGET_ROLE]. Use language from the JD. Keep base resume structure and annotate edits with short comments.
Return JSON: {latex: '...', highlights: [ {section: 'Experience', notes: '...'} ], prompt_summary: '...' }"

Short variant for single JD -> resume tailoring:
- Include placeholders: [MAX_BULLETS_PER_JOB=4], [PRIORITIZE_KEYWORDS=true]

Prompt considerations
- Prompt hashing: store prompt + params hash to ensure the same prompt isn't run twice without changes.
- Temperature: 0.0-0.3 for deterministic rewrite; higher for creative rewriting.
- Post-processing: run small sanitizer to strip unsupported LaTeX commands and ensure compile safety.

Audit & Explainability
- Ask the LLM to return matched keywords and confidence reasons.
- Store the raw LLM response and the final sanitized LaTeX.

Example small prompt snippet (for use programmatically)
"[System message...]" + "[User message with JOB and RESUME inserted]. Return only JSON with keys: latex, highlights, matched_keywords."