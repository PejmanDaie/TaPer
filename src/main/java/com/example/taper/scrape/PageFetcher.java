package com.example.taper.scrape;

import com.example.taper.config.ScrapingProperties;
import org.jsoup.Connection;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InterruptedIOException;
import java.util.concurrent.Semaphore;

/**
 * The single place an outbound page request happens. Every fetch passes the source's robots.txt
 * check, waits its turn behind {@link HostRateLimiter} for that host, and counts against a global
 * in-flight limit.
 */
@Component
public class PageFetcher {

    private static final Logger log = LoggerFactory.getLogger(PageFetcher.class);

    private final ScrapingProperties properties;
    private final RobotsGuard robotsGuard;
    private final HostRateLimiter rateLimiter;
    private final Semaphore inFlight;

    public PageFetcher( RobotsGuard robotsGuard,
                       HostRateLimiter rateLimiter) {
        this.properties = new ScrapingProperties(" ");
        this.robotsGuard = robotsGuard;
        this.rateLimiter = rateLimiter;
        this.inFlight = new Semaphore(properties.maxConcurrentFetches());
    }

    /** Fetches and parses an HTML page. */
    public Document fetch(String url, FetchPolicy policy) throws IOException {
        return request(url, policy, connection -> connection.get());
    }

    /** Fetches a response body as text, for HTML fragments and other non-document responses. */
    public String fetchText(String url, FetchPolicy policy) throws IOException {
        return request(url, policy, connection -> connection.ignoreContentType(true).execute().body());
    }

    private interface Call<T> {

        T execute(Connection connection) throws IOException;

    }

    private <T> T request(String url, FetchPolicy policy, Call<T> call) throws IOException {
        if (!robotsGuard.allowsFor(url, policy.respectRobots(), policy.sourceLabel())) {
            throw new FetchNotAllowedException(url);
        }
        try {
            inFlight.acquire();
        }
        catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new InterruptedIOException("Interrupted before fetching " + url);
        }
        try {
            rateLimiter.acquire(url, policy.minDelayMillis());
            log.debug("Fetching {} for source '{}'", url, policy.sourceLabel());
            return call.execute(connect(url));
        }
        finally {
            inFlight.release();
        }
    }

    private Connection connect(String url) {
        return Jsoup.connect(url)
                .userAgent(properties.userAgent())
                .header("Accept-Language", "en,da;q=0.8")
                .timeout(properties.timeoutMillis())
                .maxBodySize(properties.maxBodyBytes())
                .followRedirects(true);
    }
}
