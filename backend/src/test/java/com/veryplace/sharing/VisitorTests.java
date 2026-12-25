package com.veryplace.sharing;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.mock.web.MockHttpServletRequest;

class VisitorTests {

    private static final String CHROME =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/140.0.0.0 Safari/537.36";

    // Device

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            PHONE    | Mozilla/5.0 (iPhone; CPU iPhone OS 18_5 like Mac OS X) AppleWebKit/605.1.15 Version/18.5 Mobile/15E148 Safari/604.1
            PHONE    | Mozilla/5.0 (Linux; Android 10; K) AppleWebKit/537.36 Chrome/140.0.0.0 Mobile Safari/537.36
            PHONE    | Mozilla/5.0 (iPhone; CPU iPhone OS 18_5 like Mac OS X) AppleWebKit/605.1.15 Mobile/22F76 Instagram 380.0.0.28.85
            PHONE    | Opera/9.80 (Android; Opera Mini/88.0.2254/191.303; U; Mobile; en) Presto/2.12.423 Version/12.16
            TABLET   | Mozilla/5.0 (iPad; CPU OS 12_5 like Mac OS X) AppleWebKit/605.1.15 Version/12.1 Mobile/15E148 Safari/604.1
            TABLET   | Mozilla/5.0 (Linux; Android 13; SM-X700) AppleWebKit/537.36 Chrome/140.0.0.0 Safari/537.36
            COMPUTER | Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 Chrome/140.0.0.0 Safari/537.36
            COMPUTER | Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/605.1.15 Version/18.5 Safari/605.1.15
            COMPUTER | Mozilla/5.0 (X11; Linux x86_64; rv:140.0) Gecko/20100101 Firefox/140.0
            COMPUTER | Mozilla/5.0 (X11; CrOS x86_64 14541.0.0) AppleWebKit/537.36 Chrome/140.0.0.0 Safari/537.36
            UNKNOWN  | Mozilla/5.0 (PlayStation; PlayStation 5/2.26) AppleWebKit/605.1.15
            """)
    void knowsTheDevice(Device device, String userAgent) {
        var visitor = Visitor.of(requestFrom(userAgent));

        assertThat(visitor.device()).isEqualTo(device);
        assertThat(visitor.isBot()).isFalse();
    }

    // Bots

    @ParameterizedTest
    @NullSource
    @ValueSource(
            strings = {
                "",
                "WhatsApp/2.22.20.72 A",
                "facebookexternalhit/1.1 (+http://www.facebook.com/externalhit_uatext.php)",
                "TelegramBot (like TwitterBot)",
                "Slackbot-LinkExpanding 1.0 (+https://api.slack.com/robots)",
                "Mozilla/5.0 (compatible; Discordbot/2.0; +https://discordapp.com)",
                "Mozilla/5.0 (Windows NT 6.1; WOW64) SkypeUriPreview Preview/0.5",
                // The preview of iMessage.
                "Mozilla/5.0 (Macintosh; Intel Mac OS X 10_11_1) AppleWebKit/601.2.4 Version/9.0.1 Safari/601.2.4"
                        + " facebookexternalhit/1.1 Facebot Twitterbot/1.0",
                "Mozilla/5.0 (Linux; Android 6.0.1; Nexus 5X) Chrome/140.0.0.0 Mobile Safari/537.36 (compatible;"
                        + " Googlebot/2.1; +http://www.google.com/bot.html)",
                "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 HeadlessChrome/140.0.0.0 Safari/537.36",
                "curl/8.9.1",
                "python-requests/2.32.3",
                "node"
            })
    void knowsProgramsThatOpenLinksByThemselves(String userAgent) {
        assertThat(Visitor.of(requestFrom(userAgent)).isBot()).isTrue();
    }

    @Test
    void aPhoneWithBotInItsNameIsNotABot() {
        var phone =
                "Mozilla/5.0 (Linux; Android 13; CUBOT P80) AppleWebKit/537.36 Chrome/140.0.0.0 Mobile Safari/537.36";

        assertThat(Visitor.of(requestFrom(phone)).isBot()).isFalse();
    }

    // The website before

    @ParameterizedTest
    @CsvSource({
        "https://www.instagram.com/, instagram.com",
        "https://l.instagram.com/?u=https%3A%2F%2Fexample.com&e=secret, instagram.com",
        "http://lm.facebook.com/l.php, facebook.com",
        "https://m.youtube.com, youtube.com",
        "HTTPS://News.Example.CO.UK:8443/a?b#c, news.example.co.uk",
        "https://t.co/abc, t.co",
        // This is the whole domain, and not a part of another one.
        "https://m.co/, m.co"
    })
    void keepsOnlyTheDomainOfTheWebsiteBefore(String referrer, String website) {
        var request = requestFrom(CHROME);
        request.addHeader("Referer", referrer);

        assertThat(Visitor.of(request).website()).isEqualTo(website);
        assertThat(Visitor.of(requestFrom(CHROME)).comingFrom(referrer).website())
                .isEqualTo(website);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(
            strings = {
                "",
                "about:blank",
                "instagram.com",
                "android-app://com.google.android.gm/",
                "http://localhost:3000/links",
                "http://192.168.1.10/admin",
                "http://[2001:db8::1]/",
                "https://exa mple.com/",
                "https://example.com\u0000.evil.com/",
                "https://<script>.com/"
            })
    void saysNothingAboutAPlaceThatIsNotAPublicWebsite(String referrer) {
        assertThat(Visitor.of(requestFrom(CHROME)).comingFrom(referrer).website())
                .isNull();
    }

    @Test
    void aVeryLongDomainIsNotAWebsite() {
        var referrer = "https://" + "a.".repeat(200) + "com/";

        assertThat(Visitor.of(requestFrom(CHROME)).comingFrom(referrer).website())
                .isNull();
    }

    private static MockHttpServletRequest requestFrom(String userAgent) {
        var request = new MockHttpServletRequest();

        if (userAgent != null) {
            request.addHeader("User-Agent", userAgent);
        }

        return request;
    }
}
