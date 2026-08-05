package com.example.taper.service;

import com.example.taper.model.record.JobPosting;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

/**
 * Fetches job pages from arbitrary sites and reduces them to a {@link JobPosting}.
 * <p>
 * Most job boards (Greenhouse, Lever, Workday, LinkedIn, Indeed, JobIndex, …) embed a
 * schema.org {@code JobPosting} as JSON-LD, so that is tried first and gives reliable title,
 * company and location. Everything else falls back to OpenGraph tags and then to text
 * heuristics — the raw text is what the LLM works from either way.
 */
@Service
public class JobScraperService {

    private static final Logger log = LoggerFactory.getLogger(JobScraperService.class);

    private static final String USER_AGENT =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0 Safari/537.36";
    private static final int TIMEOUT_MILLIS = 15_000;
    private static final int MAX_BODY_BYTES = 4 * 1024 * 1024;

    /** Containers that usually hold the description, best guess first. */
    private static final List<String> CONTENT_SELECTORS = List.of(
            "[class*=job-description]", "[class*=jobDescription]", "[id*=job-description]",
            "[data-testid*=jobDescription]", "article", "main", "[role=main]", "#content", ".content");

    /** Chrome, banners and boilerplate that only add tokens. */
    private static final String NOISE_SELECTOR =
            "script, style, noscript, svg, nav, header, footer, aside, form, iframe, "
                    + "[class*=cookie], [id*=cookie], [class*=consent], [class*=newsletter], [aria-hidden=true]";

    private final JsonMapper jsonMapper;

    public JobScraperService(JsonMapper jsonMapper) {
        this.jsonMapper = jsonMapper;
    }

    public JobPosting scrapeFromUrl(String url) throws IOException {
        Document doc = Jsoup.connect(url)
                .userAgent(USER_AGENT)
                .header("Accept-Language", "en,da;q=0.8")
                .timeout(TIMEOUT_MILLIS)
                .maxBodySize(MAX_BODY_BYTES)
                .followRedirects(true)
                .get();
        return parse(doc, url);
    }

    /**
     * Scrapes many URLs concurrently (one virtual thread each), dropping the ones that fail so
     * a dead link or a 403 cannot take the batch down.
     */
    public List<JobPosting> scrapeAll(Collection<String> urls) {
        List<JobPosting> postings = new ArrayList<>(urls.size());
        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
            List<Future<JobPosting>> futures = urls.stream()
                    .map(url -> executor.submit(() -> scrapeFromUrl(url)))
                    .toList();
            for (Future<JobPosting> future : futures) {
                try {
                    postings.add(future.get());
                }
                catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    log.warn("Scraping interrupted after {} of {} pages", postings.size(), urls.size());
                    break;
                }
                catch (Exception ex) {
                    log.warn("Scrape failed: {}", ex.getCause() != null ? ex.getCause().getMessage() : ex.getMessage());
                }
            }
        }
        return postings;
    }

    /**
     * Collects job detail links from a listing/search page.
     *
     * @param listingUrl the search-results page
     * @param linkSelector CSS selector for the result links, e.g. {@code "a.job-card-link"}; when
     * blank, every same-host link whose href looks like a job detail page is returned
     */
    public List<String> discoverJobUrls(String listingUrl, String linkSelector) throws IOException {
        Document doc = Jsoup.connect(listingUrl)
                .userAgent(USER_AGENT)
                .timeout(TIMEOUT_MILLIS)
                .maxBodySize(MAX_BODY_BYTES)
                .get();

        Elements links = StringUtils.hasText(linkSelector) ? doc.select(linkSelector) : doc.select("a[href]");
        Set<String> urls = new LinkedHashSet<>();
        for (Element link : links) {
            String href = link.absUrl("href");
            if (!href.isBlank() && (StringUtils.hasText(linkSelector) || looksLikeJobUrl(href))) {
                urls.add(href);
            }
        }
        log.debug("Discovered {} job links on {}", urls.size(), listingUrl);
        return List.copyOf(urls);
    }

    /** Extraction from an already-fetched document — the network-free part, so it is testable. */
    public JobPosting parse(Document doc, String url) {
        JsonNode jobLd = findJobPostingLd(doc);

        String title = firstNonBlank(
                text(jobLd, "title"),
                doc.select("meta[property=og:title]").attr("content"),
                doc.selectFirst("h1") != null ? doc.selectFirst("h1").text() : null,
                doc.title());

        String company = firstNonBlank(
                jobLd != null ? text(jobLd.path("hiringOrganization"), "name") : null,
                doc.select("meta[property=og:site_name]").attr("content"),
                "Unknown company");

        String location = firstNonBlank(
                locationFromLd(jobLd),
                jobLd != null && jobLd.path("jobLocationType").asString("").contains("TELECOMMUTE") ? "Remote" : null,
                "Unspecified");

        String description = firstNonBlank(
                htmlToText(text(jobLd, "description")),
                mainContentText(doc),
                doc.body() != null ? doc.body().text() : "");

        return new JobPosting(clean(title), clean(company), clean(location), clean(description), url);
    }

    private JsonNode findJobPostingLd(Document doc) {
        for (Element script : doc.select("script[type=application/ld+json]")) {
            String json = script.data().isBlank() ? script.html() : script.data();
            if (json.isBlank()) {
                continue;
            }
            try {
                JsonNode found = findJobPostingNode(jsonMapper.readTree(json));
                if (found != null) {
                    return found;
                }
            }
            catch (JacksonException ex) {
                log.debug("Ignoring malformed JSON-LD block: {}", ex.getMessage());
            }
        }
        return null;
    }

    /** JSON-LD arrives as an object, an array, or wrapped in {@code @graph}. */
    private JsonNode findJobPostingNode(JsonNode node) {
        if (node == null || node.isNull()) {
            return null;
        }
        if (node.isArray()) {
            for (JsonNode child : node) {
                JsonNode found = findJobPostingNode(child);
                if (found != null) {
                    return found;
                }
            }
            return null;
        }
        if (!node.isObject()) {
            return null;
        }
        if (hasJobPostingType(node.path("@type"))) {
            return node;
        }
        return findJobPostingNode(node.path("@graph"));
    }

    private boolean hasJobPostingType(JsonNode typeNode) {
        if (typeNode.isArray()) {
            for (JsonNode type : typeNode) {
                if ("JobPosting".equalsIgnoreCase(type.asString(""))) {
                    return true;
                }
            }
            return false;
        }
        return "JobPosting".equalsIgnoreCase(typeNode.asString(""));
    }

    private String locationFromLd(JsonNode jobLd) {
        if (jobLd == null) {
            return null;
        }
        JsonNode location = jobLd.path("jobLocation");
        if (location.isArray() && !location.isEmpty()) {
            location = location.get(0);
        }
        JsonNode address = location.path("address");
        List<String> parts = new ArrayList<>();
        for (String field : List.of("addressLocality", "addressRegion", "addressCountry")) {
            String value = firstNonBlank(text(address, field), text(address.path(field), "name"));
            if (value != null) {
                parts.add(value);
            }
        }
        if (parts.isEmpty()) {
            return firstNonBlank(text(location, "name"), text(address, "streetAddress"));
        }
        return String.join(", ", parts);
    }

    private String mainContentText(Document doc) {
        Document working = doc.clone();
        working.select(NOISE_SELECTOR).remove();
        for (String selector : CONTENT_SELECTORS) {
            Element candidate = working.selectFirst(selector);
            if (candidate != null) {
                String text = candidate.text();
                // Short blocks are usually a breadcrumb or a widget, not the description.
                if (text.length() > 400) {
                    return text;
                }
            }
        }
        return working.body() != null ? working.body().text() : null;
    }

    private static String htmlToText(String html) {
        if (!StringUtils.hasText(html)) {
            return null;
        }
        return Jsoup.parse(html).text();
    }

    private static boolean looksLikeJobUrl(String href) {
        String lower = href.toLowerCase();
        return lower.contains("/job") || lower.contains("/jobs/") || lower.contains("/career")
                || lower.contains("/vacanc") || lower.contains("/position") || lower.contains("/stilling");
    }

    private static String text(JsonNode node, String field) {
        if (node == null) {
            return null;
        }
        JsonNode value = node.path(field);
        return value.isValueNode() ? emptyToNull(value.asString("")) : null;
    }

    private static String firstNonBlank(String... values) {
        for (String value : values) {
            String cleaned = emptyToNull(value);
            if (cleaned != null) {
                return cleaned;
            }
        }
        return null;
    }

    private static String emptyToNull(String value) {
        return StringUtils.hasText(value) ? value.strip() : null;
    }

    private static String clean(String value) {
        return value == null ? "" : value.replaceAll("\\s+", " ").strip();
    }
}
