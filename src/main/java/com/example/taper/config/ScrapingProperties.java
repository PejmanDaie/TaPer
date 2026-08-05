package com.example.taper.config;

import org.springframework.beans.factory.annotation.Value;

/**
 * Fetching behaviour shared by every source.
 *
 * @param userAgent sent on every request, and the agent name matched against robots.txt groups
 * @param timeoutMillis connect/read timeout per page
 * @param maxBodyBytes cap on a single response body
 * @param maxConcurrentFetches how many pages may be in flight at once across all hosts; each one
 * gets a virtual thread, so this bounds politeness and memory, not OS threads
 * @param robotsCacheMinutes how long a fetched robots.txt is trusted
 */
//@ConfigurationProperties(prefix = "taper.scraping")
public record ScrapingProperties(
        String userAgent,
        int timeoutMillis,
        int maxBodyBytes,
        int maxConcurrentFetches,
        int robotsCacheMinutes
) {

    private static final String DEFAULT_USER_AGENT =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0 Safari/537.36";
    @Value("${taper.scraping.timeout-millis}")
    private static int DEFAULT_TIMEOUT_MILLIS ;
    @Value("${taper.scraping.max-body-bytes}")
    private static  int DEFAULT_MAX_BODY_BYTES ;
    @Value("${taper.scraping.max-concurrent-fetches}")
    private static  int DEFAULT_MAX_CONCURRENT_FETCHES ;
    @Value("${taper.scraping.robots-cache-minutes}")
    private static int DEFAULT_ROBOTS_CACHE_MINUTES ;


    public ScrapingProperties(String userAgent) {
        this(userAgent, DEFAULT_TIMEOUT_MILLIS, DEFAULT_MAX_BODY_BYTES, DEFAULT_MAX_CONCURRENT_FETCHES, DEFAULT_ROBOTS_CACHE_MINUTES);
    }

    public ScrapingProperties {
        if (userAgent == null || userAgent.isBlank()) {
            userAgent = DEFAULT_USER_AGENT;
        }
        if (timeoutMillis <= 0) {
            timeoutMillis = 15_000;
        }
        if (maxBodyBytes <= 0) {
            maxBodyBytes = 4 * 1024 * 1024;
        }
        if (maxConcurrentFetches <= 0) {
            maxConcurrentFetches = 8;
        }
        if (robotsCacheMinutes <= 0) {
            robotsCacheMinutes = 60;
        }
    }
}
