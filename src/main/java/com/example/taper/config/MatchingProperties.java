package com.example.taper.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Knobs for the LLM matching step.
 *
 * @param maxJobTextChars raw scraped text is truncated to this many characters before it is
 * sent to the model — job pages carry a lot of boilerplate and tokens cost money
 * @param validateSchema re-prompt the model when its JSON does not satisfy the
 * {@code MatchResult} schema (Spring AI retries up to 3 times)
 * @param useProviderStructuredOutput send the schema as a provider-level constraint
 * (OpenAI Structured Outputs) instead of appending it to the prompt
 * @param concurrency how many postings are scored in parallel, one virtual thread each. Bounded
 * on purpose: unbounded fan-out at a rate-limited API converts wall-clock into 429s
 */
@ConfigurationProperties(prefix = "taper.matching")
public record MatchingProperties(
        int maxJobTextChars,
        boolean validateSchema,
        boolean useProviderStructuredOutput,
        int concurrency
) {

    public MatchingProperties {
        if (maxJobTextChars <= 0) {
            maxJobTextChars = 12_000;
        }
        if (concurrency <= 0) {
            concurrency = 4;
        }
    }
}
