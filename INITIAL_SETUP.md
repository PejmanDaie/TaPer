# Initial setup

## Prerequisites

- JDK 21
- PostgreSQL 17 with the `vector` extension (the provided default port is `25432`)
- OpenAI API key; Gemini is optional

## Environment

Copy `src/main/resources/application.example.properties` to the git-ignored `application.properties`, then configure environment variables. The example contains no secrets.

PowerShell example:

```powershell
$env:DB_URL='jdbc:postgresql://localhost:25432/postgres'
$env:DB_USERNAME='postgres'
$env:DB_PASSWORD='replace-me'
$env:OPENAI_API_KEY='replace-me'
$env:GEMINI_API_KEY='replace-me'
$env:AI_CHAT_MODEL='openai'
$env:TAPER_USERNAME='admin'
$env:TAPER_PASSWORD='replace-with-a-long-password'
```

The application uses Hibernate schema update for local development. Use migrations and `validate` in production.

## Run

```powershell
.\mvnw.cmd test
.\mvnw.cmd spring-boot:run
```

Open `http://localhost:8080/login` and sign in with `TAPER_USERNAME` / `TAPER_PASSWORD`. HTTP Basic remains available for API clients.

## First use

1. Save or upload a base resume and set it as default.
2. Create an enabled job source whose listing URL points to the liked/saved-jobs page or feed.
3. Trigger the source scrape. Each discovered URL is scraped, scored, and indexed in PGVector.
4. Tailor a selected job through the resume endpoint and download the generated PDF.

See `AI_AGENT_SETUP.md` for API examples.
