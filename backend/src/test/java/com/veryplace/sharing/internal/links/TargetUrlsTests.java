package com.veryplace.sharing.internal.links;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import com.veryplace.common.FrontendProperties;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class TargetUrlsTests {

    private final TargetUrls targetUrls = new TargetUrls(new FrontendProperties("https://www.veryplace.example"));

    // A signed address, such as a download link, breaks when we change anything after the domain.
    @ParameterizedTest
    @ValueSource(
            strings = {
                "https://example.com",
                "http://example.com/",
                "https://example.com?",
                "https://example.com:8443/a//b/../c?a=1&b=2&a=3&&d=#top",
                "https://example.com/a%2Fb?next=https://other.com/x@y&v=[1]!$'()*+,;~",
                "https://my_shop.example.co.uk/%zz",
                "https://xn--p1b6ci4b4b3a.xn--h2brj9c/",
                "https://1.example.com",
                "https://notveryplace.example"
            })
    void keepsAGoodAddressAsItIs(String targetUrl) {
        assertThat(targetUrls.clean(targetUrl)).isEqualTo(targetUrl);
    }

    @ParameterizedTest
    @CsvSource({
        "example.com,                             https://example.com",
        "example.com:8080/page,                   https://example.com:8080/page",
        "example.com/?next=http://other.com,      https://example.com/?next=http://other.com",
        "HTTP://Example.COM/Page,                 http://example.com/Page",
        "https://example.com/my trip?q=a b,       https://example.com/my%20trip?q=a%20b",
        "'https://example.com/<\"{|}\\^`>',        https://example.com/%3C%22%7B%7C%7D%5C%5E%60%3E",
        "https://उदाहरण.भारत/गोवा,                 https://xn--p1b6ci4b4b3a.xn--h2brj9c/%E0%A4%97%E0%A5%8B%E0%A4%B5%E0%A4%BE",
    })
    void writesAnAddressTheWayABrowserDoes(String typed, String targetUrl) {
        assertThat(targetUrls.clean(typed)).isEqualTo(targetUrl);
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                // Not a website
                "hello",
                "https://",
                "https:///page",
                "//example.com",
                "https:example.com",
                "javascript:alert(1)",
                "javascript://example.com/%0aalert(1)",
                "JavaScript://example.com",
                "data:text/html,hello",
                "mailto:raj@example.com",
                "tel:12345",
                "ftp://example.com",
                "blob:https://example.com/1",

                // Looks like one website and opens another one
                "https://google.com@evil.com",
                "https://google.com:443@evil.com",
                "https://google.com\\@evil.com",
                "https://google.com\uff0fevil.com",
                "https:\\\\evil.com",
                "https://goo gle.com",
                "https://goo\tgle.com",
                "https://ex%61mple.com",
                "https://stra\u00dfe.de",

                // Only works in a home or an office
                "localhost:3000",
                "http://router/",
                "http://nas.local",
                "http://wiki.internal",
                "http://app.localhost",

                // Only numbers
                "http://192.168.1.1/reboot",
                "https://203.0.113.5",
                "http://2130706433",
                "http://0x7f.1",
                "http://127.0.0.0x1",
                "http://[::1]/",

                // Broken
                "https://example..com",
                "https://.example.com",
                "https://example.com.",
                "https://example.com:",
                "https://example.com:99999",
                "https://example.com:port",
                "https://example.com/\r\nSet-Cookie:a=b",
                "https://example.com/\u0000"
            })
    void refusesEverythingElse(String typed) {
        assertThatExceptionOfType(InvalidLinkTargetException.class).isThrownBy(() -> targetUrls.clean(typed));
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "https://www.veryplace.example/s/k7m2xq9r",
                "https://veryplace.example",
                "VERYPLACE.example/s/k7m2xq9r",
                "http://api.veryplace.example:8080"
            })
    void refusesOurOwnWebsite(String typed) {
        assertThatExceptionOfType(LinkTargetOnVeryplaceException.class).isThrownBy(() -> targetUrls.clean(typed));
    }

    @Test
    void acceptsAtMost2048Characters() {
        var start = "https://example.com/";
        var longest = start + "a".repeat(2048 - start.length());

        assertThat(targetUrls.clean(longest)).isEqualTo(longest);
        assertTooLong(longest + "a");
        assertTooLong("a.".repeat(1_000_000));
    }

    // One Hindi letter becomes nine characters.
    @Test
    void countsTheCharactersThatWeSave() {
        assertTooLong("https://example.com/" + "ग".repeat(300));
    }

    private void assertTooLong(String typed) {
        assertThatExceptionOfType(LinkTargetTooLongException.class).isThrownBy(() -> targetUrls.clean(typed));
    }
}
