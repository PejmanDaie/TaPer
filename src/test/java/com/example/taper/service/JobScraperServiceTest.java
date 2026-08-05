package com.example.taper.service;

import com.example.taper.model.record.JobPosting;
import org.jsoup.Jsoup;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;

/** Extraction only — {@link JobScraperService#parse} never touches the network. */
class JobScraperServiceTest {

    private static final String URL = "https://boards.example.com/acme/jobs/42";

    private final JobScraperService scraper = new JobScraperService(JsonMapper.builder().build());

    @Test
    void prefersSchemaOrgJsonLd() {
        String html = """
                <html><head><title>Acme Careers | Jobs</title>
                <script type="application/ld+json">
                {
                  "@context": "https://schema.org",
                  "@type": "JobPosting",
                  "title": "Senior Java Engineer",
                  "employmentType": "FULL_TIME",
                  "hiringOrganization": { "@type": "Organization", "name": "Acme A/S" },
                  "jobLocation": { "@type": "Place", "address": {
                      "addressLocality": "Copenhagen", "addressCountry": "DK" } },
                  "description": "<p>You will build <b>Spring Boot</b> services.</p>"
                }
                </script></head>
                <body><nav>Cookies</nav><h1>Wrong heading</h1></body></html>
                """;

        JobPosting posting = scraper.parse(Jsoup.parse(html, URL), URL);

        assertThat(posting.title()).isEqualTo("Senior Java Engineer");
        assertThat(posting.company()).isEqualTo("Acme A/S");
        assertThat(posting.location()).isEqualTo("Copenhagen, DK");
        assertThat(posting.rawDescription()).isEqualTo("You will build Spring Boot services.");
        assertThat(posting.sourceUrl()).isEqualTo(URL);
    }

    @Test
    void findsJobPostingNestedInAGraphArray() {
        String html = """
                <html><head>
                <script type="application/ld+json">
                {"@graph": [
                   {"@type": "BreadcrumbList"},
                   {"@type": ["JobPosting", "Thing"], "title": "Backend Developer",
                    "jobLocationType": "TELECOMMUTE",
                    "hiringOrganization": {"name": "Globex"}}
                ]}
                </script></head><body>Body text</body></html>
                """;

        JobPosting posting = scraper.parse(Jsoup.parse(html, URL), URL);

        assertThat(posting.title()).isEqualTo("Backend Developer");
        assertThat(posting.company()).isEqualTo("Globex");
        assertThat(posting.location()).isEqualTo("Remote");
    }

    @Test
    void fallsBackToOpenGraphAndMainContentWhenThereIsNoJsonLd() {
        String description = "We are looking for a backend engineer. ".repeat(20);
        String html = """
                <html><head>
                <title>Careers</title>
                <meta property="og:title" content="Platform Engineer"/>
                <meta property="og:site_name" content="Initech"/>
                </head>
                <body>
                  <nav>Home Jobs Login</nav>
                  <div class="cookie-banner">We use cookies</div>
                  <main>%s</main>
                  <footer>All rights reserved</footer>
                </body></html>
                """.formatted(description);

        JobPosting posting = scraper.parse(Jsoup.parse(html, URL), URL);

        assertThat(posting.title()).isEqualTo("Platform Engineer");
        assertThat(posting.company()).isEqualTo("Initech");
        assertThat(posting.location()).isEqualTo("Unspecified");
        assertThat(posting.rawDescription())
                .startsWith("We are looking for a backend engineer.")
                .doesNotContain("cookies", "All rights reserved", "Login");
    }

    @Test
    void ignoresMalformedJsonLdInsteadOfFailing() {
        String html = """
                <html><head>
                <script type="application/ld+json">{ this is not json </script>
                <meta property="og:title" content="Data Engineer"/>
                </head><body>Some body text</body></html>
                """;

        JobPosting posting = scraper.parse(Jsoup.parse(html, URL), URL);

        assertThat(posting.title()).isEqualTo("Data Engineer");
        assertThat(posting.rawDescription()).isEqualTo("Some body text");
    }

    @Test
    void discoversNothingFromAnEmptyDocumentWithoutThrowing() {
        JobPosting posting = scraper.parse(Jsoup.parse("<html><body></body></html>", URL), URL);

        assertThat(posting.company()).isEqualTo("Unknown company");
        assertThat(posting.rawDescription()).isEmpty();
    }
}
