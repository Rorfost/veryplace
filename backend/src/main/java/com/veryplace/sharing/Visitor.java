package com.veryplace.sharing;

import com.veryplace.common.ClientAddress;
import jakarta.servlet.http.HttpServletRequest;
import java.net.URI;
import java.util.Locale;
import java.util.regex.Pattern;
import org.springframework.http.HttpHeaders;

/**
 * Someone who opens a shared item. Everything here comes from the browser, so it can be wrong. Never use it to decide
 * what a visitor may see.
 *
 * @param address the network address. Only to stop someone who guesses. Never save it with the opens
 * @param website where the visitor clicked the link, such as "instagram.com", or {@code null} when we do not know it
 * @param isBot a program that opens links by itself, such as the preview of a chat app or a search engine
 */
public record Visitor(String address, String website, Device device, boolean isBot) {

    /** Every browser starts with one of these words. "Opera/" is Opera Mini. */
    private static final Pattern BROWSER = Pattern.compile("^(Mozilla|Opera)/");

    /** Bots that also start like a browser. "Cubot" makes phones. */
    private static final Pattern BOT =
            Pattern.compile("(?<!cu)bot\\b|crawler|spider|preview|headless|\\+https?://", Pattern.CASE_INSENSITIVE);

    private static final Pattern DOMAIN = Pattern.compile("([a-z0-9-]{1,63}\\.)+[a-z][a-z0-9-]{1,62}");

    private static final int LONGEST_DOMAIN = 253;

    /** The same website for phones, or for links that leave it. So "l.instagram.com" is "instagram.com". */
    private static final Pattern OTHER_START = Pattern.compile("^(www|m|l|lm)\\.(?=.+\\.)");

    public static Visitor of(HttpServletRequest request) {
        String userAgent = request.getHeader(HttpHeaders.USER_AGENT);
        String text = userAgent == null ? "" : userAgent;

        return new Visitor(
                ClientAddress.of(request),
                websiteOf(request.getHeader(HttpHeaders.REFERER)),
                Device.of(request, text),
                !BROWSER.matcher(text).find() || BOT.matcher(text).find());
    }

    /**
     * For a request that comes from our own page. Then the page says where the visitor was before.
     *
     * @param referrer the full address, or {@code null}
     */
    public Visitor comingFrom(String referrer) {
        return new Visitor(address, websiteOf(referrer), device, isBot);
    }

    /** Only the domain. The rest of the address can be private, such as a search or a name. */
    private static String websiteOf(String referrer) {
        URI address;

        try {
            address = URI.create(referrer == null ? "" : referrer);
        } catch (IllegalArgumentException exception) {
            return null;
        }

        if (address.getHost() == null || !isWebsite(address.getScheme())) {
            return null;
        }

        String domain = address.getHost().toLowerCase(Locale.ROOT);

        // Not for names in a private network, and not for network addresses such as 192.0.2.1.
        if (domain.length() > LONGEST_DOMAIN || !DOMAIN.matcher(domain).matches()) {
            return null;
        }

        return OTHER_START.matcher(domain).replaceFirst("");
    }

    private static boolean isWebsite(String scheme) {
        return "https".equalsIgnoreCase(scheme) || "http".equalsIgnoreCase(scheme);
    }
}
