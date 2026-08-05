package com.example.taper.model;

/**
 * How job URLs are discovered for a {@link com.example.taper.model.entity.JobSource}.
 */
public enum JobSourceType {

    /**
     * A search/listing page on any job board: follow {@code linkSelector} (or auto-detect
     * job-looking links) and scrape each result.
     */
    GENERIC_LISTING,

    /**
     * A fixed list of LinkedIn job URLs supplied by you — from job alert emails, saved jobs or a
     * pasted list. Detail pages ({@code /jobs/view/<id>}) are not disallowed by LinkedIn's
     * robots.txt and carry schema.org JSON-LD, so this is the path that works without fighting
     * anyone. Put the URLs in {@code listingUrl}, newline- or comma-separated.
     */
    LINKEDIN_JOB_URLS,

    /**
     * LinkedIn's logged-out guest search endpoint. {@code /jobs-guest/} is Disallow-ed in
     * LinkedIn's robots.txt for every agent except their own bot, so this only runs when the
     * source sets {@code respectRobots=false} — an explicit decision, made per source.
     */
    LINKEDIN_GUEST_SEARCH
}
