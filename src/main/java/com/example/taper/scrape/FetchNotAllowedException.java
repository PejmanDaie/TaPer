package com.example.taper.scrape;

import java.io.IOException;

/** Thrown when robots.txt disallows a URL, so callers can count it separately from a failure. */
public class FetchNotAllowedException extends IOException {

    public FetchNotAllowedException(String url) {
        super("Disallowed by robots.txt: " + url);
    }
}
