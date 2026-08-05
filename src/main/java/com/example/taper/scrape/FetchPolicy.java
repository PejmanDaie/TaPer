package com.example.taper.scrape;

import com.example.taper.model.entity.JobSource;

/**
 * Per-source fetching rules: how hard we may push a host, and whether its robots.txt applies.
 *
 * @param sourceLabel source name, used in log lines
 * @param minDelayMillis minimum gap between two requests to the same host
 * @param respectRobots whether robots.txt is honoured for this source
 */
public record FetchPolicy(String sourceLabel, long minDelayMillis, boolean respectRobots) {

    public static FetchPolicy of(JobSource source) {
        return new FetchPolicy(source.getName(), source.getMinDelayMillis(), source.isRespectRobots());
    }

    /** Polite defaults for ad-hoc use outside a configured source. */
    public static FetchPolicy defaults() {
        return new FetchPolicy("ad-hoc", 1_500, true);
    }
}
