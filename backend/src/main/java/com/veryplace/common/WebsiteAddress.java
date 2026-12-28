package com.veryplace.common;

import java.net.IDN;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.web.util.UriUtils;

/**
 * The address of a public website, written the way a browser does. The rules are strict, because a strange spelling can
 * look like one website and open another one. Everything after the domain stays the same, because a signed address, such
 * as a download link, breaks when we change it.
 *
 * @param scheme "http" or "https"
 * @param domain in small letters, and never an IP address or a name like "router"
 * @param port -1 when the address has none
 * @param rest the path and everything after it, such as "/news?page=2". Can be empty
 */
public record WebsiteAddress(String scheme, String domain, int port, String rest) {

    /** The database has the same limit. Check the typed text and the finished address. */
    public static final int MAX_LENGTH = 2048;

    private static final int NO_PORT = -1;
    private static final int MAX_PORT = 65_535;

    private static final Pattern SCHEME = Pattern.compile("[a-z][a-z0-9+.-]*://", Pattern.CASE_INSENSITIVE);

    // Java and browsers read ß, ς and two invisible characters in a domain differently, so they could open another
    // website than the one that we checked.
    private static final Pattern WEBSITE = Pattern.compile(
            "(?<scheme>https?)://(?<host>[^/?#:ßς\\u200c\\u200d]+)(:(?<port>[0-9]{1,5}))?(?<rest>[/?#]\\P{Cntrl}*)?",
            Pattern.CASE_INSENSITIVE);

    /** Has at least one dot, and does not end with a number. So it is never an IP address or a name like "router". */
    private static final Pattern DOMAIN = Pattern.compile("[a-z0-9_-]+(\\.[a-z0-9_-]+)*\\.[a-z][a-z0-9-]*");

    /** Domains for homes and offices. Other people cannot open them. */
    private static final Set<String> PRIVATE_ENDINGS =
            Set.of("arpa", "corp", "home", "internal", "lan", "local", "localhost");

    // The sign % is not here, so "%20" stays "%20".
    private static final Pattern NEEDS_ENCODING = Pattern.compile("[^a-zA-Z0-9%/?#\\[\\]@!$&'()*+,;=:._~-]+");

    /**
     * @param typed may start without "https://"
     * @return empty when it is not the address of a public website
     */
    public static Optional<WebsiteAddress> read(String typed) {
        Matcher website = WEBSITE.matcher(SCHEME.matcher(typed).lookingAt() ? typed : "https://" + typed);

        if (!website.matches()) {
            return Optional.empty();
        }

        String domain = toAscii(website.group("host")).toLowerCase(Locale.ROOT);
        String portText = website.group("port");
        int port = portText == null ? NO_PORT : Integer.parseInt(portText);

        if (!isPublic(domain) || port > MAX_PORT) {
            return Optional.empty();
        }

        String scheme = website.group("scheme").toLowerCase(Locale.ROOT);

        return Optional.of(new WebsiteAddress(scheme, domain, port, encode(website.group("rest"))));
    }

    private static boolean isPublic(String domain) {
        String ending = domain.substring(domain.lastIndexOf('.') + 1);

        return DOMAIN.matcher(domain).matches() && !PRIVATE_ENDINGS.contains(ending);
    }

    /**
     * Domains in other languages have a second form for computers, such as "xn--p1b6ci4b4b3a". Returns an empty text for
     * a domain that cannot exist.
     */
    private static String toAscii(String host) {
        try {
            return IDN.toASCII(host);
        } catch (IllegalArgumentException _) {
            return "";
        }
    }

    private static String encode(String rest) {
        if (rest == null) {
            return "";
        }

        return NEEDS_ENCODING.matcher(rest).replaceAll(part -> UriUtils.encode(part.group(), StandardCharsets.UTF_8));
    }

    /** The website without the path, such as "https://example.com". */
    public String origin() {
        return scheme + "://" + domain + (port == NO_PORT ? "" : ":" + port);
    }

    @Override
    public String toString() {
        return origin() + rest;
    }
}
