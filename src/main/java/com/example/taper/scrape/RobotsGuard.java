package com.example.taper.scrape;

import com.example.taper.config.ScrapingProperties;
import org.jsoup.HttpStatusException;
import org.jsoup.Jsoup;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.URI;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

/**
 * Checks a URL against the site's {@code robots.txt}, caching one parsed file per origin.
 * <p>
 * Matching follows RFC 9309: the group for the most specific matching user-agent wins, and within
 * a group the longest matching rule wins with {@code Allow} breaking ties. {@code *} and
 * {@code $} in rule paths are honoured.
 */
@Component
public class RobotsGuard {

    private static final Logger log = LoggerFactory.getLogger(RobotsGuard.class);

    /** Seam for tests: hand back a robots.txt body without going near the network. */
    public interface Fetcher {

        /**
         * @return the robots.txt body, or {@code null} when the site has none (404)
         * @throws IOException if the file could not be retrieved
         */
        String fetch(String robotsUrl) throws IOException;

    }

    private final ScrapingProperties properties;
    private final Fetcher fetcher;
    private final Map<String, CachedRules> cache = new ConcurrentHashMap<>();

    public RobotsGuard(){
        this(new ScrapingProperties("123"));
    }

    public RobotsGuard(ScrapingProperties properties) {
        this(properties, defaultFetcher(properties));
    }

    public RobotsGuard(ScrapingProperties properties, Fetcher fetcher) {
        this.properties = properties;
        this.fetcher = fetcher;
    }

    private static Fetcher defaultFetcher(ScrapingProperties properties) {
        return robotsUrl -> {
            try {
                return Jsoup.connect(robotsUrl)
                        .userAgent(properties.userAgent())
                        .timeout(properties.timeoutMillis())
                        .ignoreContentType(true)
                        .execute()
                        .body();
            }
            catch (HttpStatusException ex) {
                if (ex.getStatusCode() >= 400 && ex.getStatusCode() < 500) {
                    return null; // No robots.txt: everything is allowed.
                }
                throw ex;
            }
        };
    }

    /** Whether our configured user agent may fetch this URL. */
    public boolean allows(String url) {
        try {
            URI uri = URI.create(url);
            if (uri.getHost() == null) {
                return true;
            }
            String path = uri.getRawPath() == null || uri.getRawPath().isEmpty() ? "/" : uri.getRawPath();
            if (uri.getRawQuery() != null) {
                path = path + "?" + uri.getRawQuery();
            }
            return rulesFor(uri).allows(path);
        }
        catch (IllegalArgumentException ex) {
            log.debug("Not a usable URL, allowing: {}", url);
            return true;
        }
    }

    /**
     * Same check, but a source may opt out. Opting out is logged every time so it never becomes
     * invisible.
     *
     * @param respectRobots when false, the check is skipped for this source
     * @param sourceLabel source name, for the log line
     */
    public boolean allowsFor(String url, boolean respectRobots, String sourceLabel) {
        if (!respectRobots) {
            if (!allows(url)) {
                log.warn("Source '{}' is configured with respectRobots=false and is fetching {}, "
                        + "which its robots.txt disallows.", sourceLabel, url);
            }
            return true;
        }
        boolean allowed = allows(url);
        if (!allowed) {
            log.info("Skipping {} — disallowed by robots.txt for source '{}'", url, sourceLabel);
        }
        return allowed;
    }

    private Rules rulesFor(URI uri) {
        String origin = uri.getScheme() + "://" + uri.getAuthority();
        CachedRules cached = cache.get(origin);
        if (cached != null && !cached.isExpired(properties.robotsCacheMinutes())) {
            return cached.rules();
        }
        Rules rules = load(origin);
        cache.put(origin, new CachedRules(rules, Instant.now()));
        return rules;
    }

    private Rules load(String origin) {
        try {
            String body = fetcher.fetch(origin + "/robots.txt");
            if (body == null) {
                return Rules.allowAll();
            }
            return parse(body, properties.userAgent());
        }
        catch (IOException ex) {
            // RFC 9309 treats a server error as "disallow everything"; anything else (DNS, reset)
            // is more likely our problem than a crawl ban, so keep going and say so.
            if (ex instanceof HttpStatusException statusException && statusException.getStatusCode() >= 500) {
                log.warn("robots.txt for {} returned {} — treating the whole origin as disallowed",
                        origin, statusException.getStatusCode());
                return Rules.denyAll();
            }
            log.warn("Could not read robots.txt for {} ({}); proceeding without it", origin, ex.getMessage());
            return Rules.allowAll();
        }
    }

    /** Parses robots.txt, keeping only the group that best matches {@code userAgent}. */
    static Rules parse(String body, String userAgent) {
        Map<String, List<Rule>> groups = new LinkedHashMap<>();
        List<String> currentAgents = new ArrayList<>();
        boolean readingAgents = false;

        for (String rawLine : body.split("\\R")) {
            String line = stripComment(rawLine).strip();
            if (line.isEmpty()) {
                continue;
            }
            int colon = line.indexOf(':');
            if (colon < 0) {
                continue;
            }
            String field = line.substring(0, colon).strip().toLowerCase(Locale.ROOT);
            String value = line.substring(colon + 1).strip();

            switch (field) {
                case "user-agent" -> {
                    if (!readingAgents) {
                        currentAgents.clear();
                        readingAgents = true;
                    }
                    currentAgents.add(value.toLowerCase(Locale.ROOT));
                    groups.computeIfAbsent(value.toLowerCase(Locale.ROOT), agent -> new ArrayList<>());
                }
                case "disallow", "allow" -> {
                    readingAgents = false;
                    boolean allow = field.equals("allow");
                    for (String agent : currentAgents) {
                        // An empty Disallow means "nothing is disallowed" — skip it entirely.
                        if (!allow && value.isEmpty()) {
                            continue;
                        }
                        groups.computeIfAbsent(agent, key -> new ArrayList<>()).add(new Rule(allow, value));
                    }
                }
                default -> readingAgents = false;
            }
        }
        return new Rules(selectGroup(groups, userAgent));
    }

    /** Most specific match: the longest declared agent token contained in our user agent. */
    private static List<Rule> selectGroup(Map<String, List<Rule>> groups, String userAgent) {
        String agent = userAgent == null ? "" : userAgent.toLowerCase(Locale.ROOT);
        String best = null;
        for (String declared : groups.keySet()) {
            if (declared.equals("*") || declared.isEmpty()) {
                continue;
            }
            if (agent.contains(declared) && (best == null || declared.length() > best.length())) {
                best = declared;
            }
        }
        if (best != null) {
            return groups.get(best);
        }
        return groups.getOrDefault("*", List.of());
    }

    private static String stripComment(String line) {
        int hash = line.indexOf('#');
        return hash < 0 ? line : line.substring(0, hash);
    }

    record Rule(boolean allow, String path, Pattern pattern, int specificity) {

        Rule(boolean allow, String path) {
            this(allow, path, toPattern(path), path.replace("*", "").replace("$", "").length());
        }

        boolean matches(String requestPath) {
            return pattern.matcher(requestPath).find();
        }

        private static Pattern toPattern(String path) {
            StringBuilder regex = new StringBuilder("^");
            for (int i = 0; i < path.length(); i++) {
                char c = path.charAt(i);
                switch (c) {
                    case '*' -> regex.append(".*");
                    case '$' -> {
                        if (i == path.length() - 1) {
                            regex.append('$');
                        }
                        else {
                            regex.append("\\$");
                        }
                    }
                    default -> regex.append(Pattern.quote(String.valueOf(c)));
                }
            }
            return Pattern.compile(regex.toString());
        }
    }

    record Rules(List<Rule> rules) {

        static Rules allowAll() {
            return new Rules(List.of());
        }

        static Rules denyAll() {
            return new Rules(List.of(new Rule(false, "/")));
        }

        boolean allows(String path) {
            Rule winner = null;
            for (Rule rule : rules) {
                if (!rule.matches(path)) {
                    continue;
                }
                if (winner == null
                        || rule.specificity() > winner.specificity()
                        // Equal specificity: Allow wins.
                        || (rule.specificity() == winner.specificity() && rule.allow())) {
                    winner = rule;
                }
            }
            return winner == null || winner.allow();
        }
    }

    private record CachedRules(Rules rules, Instant fetchedAt) {

        boolean isExpired(int cacheMinutes) {
            return Duration.between(fetchedAt, Instant.now()).toMinutes() >= cacheMinutes;
        }
    }
}
