package com.veryplace.sharing.internal.links;

import com.veryplace.common.FrontendProperties;
import java.net.IDN;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;
import org.springframework.web.util.UriUtils;

/**
 * Checks the address behind a short link, and writes it the way a browser does. It is strict, because a strange spelling
 * can look like one website and open another one. Everything after the domain stays the same, because a signed address,
 * such as a download link, breaks when we change it.
 */
@Component
class TargetUrls {

    /** The database has the same limit. */
    private static final int MAX_LENGTH = 2048;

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

    private final String ourDomain;

    TargetUrls(FrontendProperties frontend) {
        this.ourDomain = URI.create(frontend.address())
                .getHost()
                .toLowerCase(Locale.ROOT)
                .replaceFirst("^www\\.", "");
    }

    /** @param typed may start without "https://" */
    String clean(String typed) {
        refuseLongerThanAllowed(typed);

        Matcher website = WEBSITE.matcher(SCHEME.matcher(typed).lookingAt() ? typed : "https://" + typed);

        if (!website.matches()) {
            throw new InvalidLinkTargetException();
        }

        String targetUrl = website.group("scheme").toLowerCase(Locale.ROOT)
                + "://"
                + cleanDomain(website.group("host"))
                + cleanPort(website.group("port"))
                + encode(website.group("rest"));

        refuseLongerThanAllowed(targetUrl);

        return targetUrl;
    }

    private String cleanDomain(String host) {
        String domain = toAscii(host).toLowerCase(Locale.ROOT);
        String ending = domain.substring(domain.lastIndexOf('.') + 1);

        if (!DOMAIN.matcher(domain).matches() || PRIVATE_ENDINGS.contains(ending)) {
            throw new InvalidLinkTargetException();
        }

        // A short link to a short link could open itself again and again.
        if (domain.equals(ourDomain) || domain.endsWith("." + ourDomain)) {
            throw new LinkTargetOnVeryplaceException();
        }

        return domain;
    }

    /** Domains in other languages have a second form for computers, such as "xn--p1b6ci4b4b3a". */
    private static String toAscii(String host) {
        try {
            return IDN.toASCII(host);
        } catch (IllegalArgumentException _) {
            throw new InvalidLinkTargetException();
        }
    }

    private static String cleanPort(String port) {
        if (port == null) {
            return "";
        }

        if (Integer.parseInt(port) > MAX_PORT) {
            throw new InvalidLinkTargetException();
        }

        return ":" + port;
    }

    private static String encode(String rest) {
        if (rest == null) {
            return "";
        }

        return NEEDS_ENCODING.matcher(rest).replaceAll(part -> UriUtils.encode(part.group(), StandardCharsets.UTF_8));
    }

    private static void refuseLongerThanAllowed(String url) {
        if (url.length() > MAX_LENGTH) {
            throw new LinkTargetTooLongException();
        }
    }
}
