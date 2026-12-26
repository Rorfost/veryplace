package com.veryplace.sharing.internal.links;

import com.veryplace.common.RateLimit;
import com.veryplace.common.RateLimiter;
import java.net.http.HttpClient;
import java.time.Duration;
import java.time.Instant;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

/**
 * Asks Google Web Risk if a website is known for phishing, malware or unwanted software. It is off without a key.
 *
 * <p>This is the only class that talks to Google about links, so another service could take its place.
 */
@Slf4j
@Component
@EnableConfigurationProperties(WebRiskProperties.class)
class WebRisk {

    /** Google gives 100,000 checks in one month for free. With this limit, we never pay for more. */
    private static final RateLimit PER_DAY = new RateLimit("web-risk", 3_000, Duration.ofDays(1));

    /** Somebody waits for the answer, so a slow one must not stop them. */
    private static final Duration LONGEST_WAIT = Duration.ofSeconds(1);

    private static final Duration SAFE_FOR = Duration.ofDays(1);

    private static final String QUESTION =
            "?threatTypes=SOCIAL_ENGINEERING&threatTypes=MALWARE&threatTypes=UNWANTED_SOFTWARE&uri={uri}";

    private final WebRiskProperties settings;
    private final RateLimiter rateLimiter;
    private final RestClient google;

    WebRisk(WebRiskProperties settings, RateLimiter rateLimiter) {
        this.settings = settings;
        this.rateLimiter = rateLimiter;

        JdkClientHttpRequestFactory requests = new JdkClientHttpRequestFactory(
                HttpClient.newBuilder().connectTimeout(LONGEST_WAIT).build());
        requests.setReadTimeout(LONGEST_WAIT);

        this.google = RestClient.builder().requestFactory(requests).build();
    }

    boolean isOn() {
        return settings.isOn();
    }

    /** Do not call it inside a transaction, because Google may need a moment. */
    WebsiteCheck check(String targetUrl) {
        if (!isOn() || !rateLimiter.tryOnce(PER_DAY, "all links")) {
            return WebsiteCheck.NO_ANSWER;
        }

        try {
            Answer answer = google.get()
                    .uri(settings.address() + QUESTION, withoutPrivateParts(targetUrl))
                    .header("X-Goog-Api-Key", settings.apiKey())
                    .retrieve()
                    .body(Answer.class);

            return toCheck(answer);
        } catch (RestClientResponseException exception) {
            log.warn(
                    "Web Risk refused our question, status {}",
                    exception.getStatusCode().value());
        } catch (RestClientException exception) {
            log.warn("Web Risk did not answer");
        }

        return WebsiteCheck.NO_ANSWER;
    }

    /** The parts after "?" and "#" often hold private codes, and Google does not need them to know the page. */
    private static String withoutPrivateParts(String targetUrl) {
        return targetUrl.split("[?#]", 2)[0];
    }

    private static WebsiteCheck toCheck(Answer answer) {
        if (answer == null || answer.threat() == null) {
            return new WebsiteCheck(false, Instant.now().plus(SAFE_FOR));
        }

        // Google allows a warning only until this time. After it, we must ask again.
        return new WebsiteCheck(true, answer.threat().expireTime());
    }

    /** @param threat empty when Google does not know the website as dangerous */
    record Answer(Threat threat) {}

    record Threat(Instant expireTime) {}
}
