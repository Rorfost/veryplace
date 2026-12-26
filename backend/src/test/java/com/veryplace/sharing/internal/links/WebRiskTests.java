package com.veryplace.sharing.internal.links;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.veryplace.common.RateLimiter;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

@ExtendWith(OutputCaptureExtension.class)
class WebRiskTests {

    private static final String WEBSITE = "https://example.com/goa";

    private final FakeWebRisk google = new FakeWebRisk();
    private final RateLimiter rateLimiter = mock();

    @BeforeEach
    void allowEverything() {
        when(rateLimiter.tryOnce(any(), anyString())).thenReturn(true);
    }

    @AfterEach
    void stopGoogle() {
        google.stop();
    }

    @Test
    void aWebsiteThatGoogleDoesNotKnowIsFineForOneDay() {
        var check = webRisk(FakeWebRisk.KEY).check(WEBSITE);

        assertThat(check.isDangerous()).isFalse();
        assertThat(check.checkAgainAt())
                .isBetween(
                        Instant.now().plus(23, ChronoUnit.HOURS), Instant.now().plus(1, ChronoUnit.DAYS));
        assertThat(google.questions())
                .containsExactly("threatTypes=SOCIAL_ENGINEERING&threatTypes=MALWARE&threatTypes=UNWANTED_SOFTWARE"
                        + "&uri=https://example.com/goa");
    }

    @Test
    void aWarningIsTrueOnlyAsLongAsGoogleSays() {
        var until = Instant.now().plusSeconds(300).truncatedTo(ChronoUnit.MILLIS);
        google.sayDangerous(until);

        assertThat(webRisk(FakeWebRisk.KEY).check(WEBSITE)).isEqualTo(new WebsiteCheck(true, until));
    }

    @ParameterizedTest
    @CsvSource({
        "https://example.com/a?token=secret&b=1#c, https://example.com/a",
        "https://example.com/a#secret?b, https://example.com/a",
        "https://example.com?secret, https://example.com",
        "https://example.com/a%20b&uri=x/, https://example.com/a%20b&uri=x/",
    })
    void googleNeverGetsThePartWithPrivateCodes(String targetUrl, String sent) {
        webRisk(FakeWebRisk.KEY).check(targetUrl);

        assertThat(google.questions()).singleElement().asString().endsWith("&uri=" + sent);
    }

    @Test
    void asksNobodyWithoutAKey() {
        var webRisk = webRisk("");

        assertThat(webRisk.isOn()).isFalse();
        assertThat(webRisk.check(WEBSITE).hasAnswer()).isFalse();
        assertThat(google.questions()).isEmpty();
    }

    @Test
    void asksNobodyWhenTheFreeChecksOfTheDayAreUsedUp() {
        when(rateLimiter.tryOnce(any(), anyString())).thenReturn(false);

        assertThat(webRisk(FakeWebRisk.KEY).check(WEBSITE).hasAnswer()).isFalse();
        assertThat(google.questions()).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(ints = {400, 403, 429, 500, 503})
    void hasNoAnswerWhenGoogleRefuses(int status, CapturedOutput output) {
        google.fail(status);

        assertThat(webRisk(FakeWebRisk.KEY).check(WEBSITE)).isEqualTo(WebsiteCheck.NO_ANSWER);
        assertThat(output)
                .contains("status " + status)
                .doesNotContain(FakeWebRisk.KEY)
                .doesNotContain(WEBSITE);
    }

    @Test
    void doesNotWaitLongForGoogle(CapturedOutput output) {
        google.waitBeforeEveryAnswer(Duration.ofSeconds(4));
        var start = Instant.now();

        assertThat(webRisk(FakeWebRisk.KEY).check(WEBSITE)).isEqualTo(WebsiteCheck.NO_ANSWER);
        assertThat(Duration.between(start, Instant.now())).isLessThan(Duration.ofSeconds(3));
        assertThat(output)
                .contains("did not answer")
                .doesNotContain(FakeWebRisk.KEY)
                .doesNotContain(WEBSITE);
    }

    @Test
    void theKeyIsNotInTheText() {
        assertThat(new WebRiskProperties(FakeWebRisk.KEY, google.address()))
                .hasToString("WebRiskProperties[isOn=true]");
    }

    private WebRisk webRisk(String key) {
        return new WebRisk(new WebRiskProperties(key, google.address()), rateLimiter);
    }
}
