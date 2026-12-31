package com.veryplace.common;

import jakarta.servlet.http.HttpServletRequest;
import java.util.Arrays;
import java.util.regex.Pattern;
import org.springframework.http.HttpHeaders;

/**
 * The names of a browser and its system, such as "Chrome" and "Windows". A name is null when we do not know it.
 *
 * <p>This is only to show users which device it was. Anyone can send a wrong text, so never use it for a decision.
 */
public record Browser(String name, String system) {

    // The order counts, because browsers also name others. Edge says "Chrome" and "Safari" too.
    private static final Mark[] BROWSERS = {
        new Mark("Edge", "Edg/", "EdgA/", "EdgiOS/"),
        new Mark("Opera", "OPR/", "OPT/"),
        new Mark("Samsung Internet", "SamsungBrowser/"),
        new Mark("Firefox", "Firefox/", "FxiOS/"),
        new Mark("Chrome", "Chrome/", "CriOS/"),
        new Mark("Safari", "Safari/")
    };

    // An iPhone also says "Mac OS X", and Android says "Linux".
    private static final Mark[] SYSTEMS = {
        new Mark("iPhone", "iPhone"),
        new Mark("iPad", "iPad"),
        new Mark("Android", "Android"),
        new Mark("Windows", "Windows"),
        new Mark("Mac", "Mac OS X"),
        new Mark("ChromeOS", "CrOS"),
        new Mark("Linux", "Linux")
    };

    /** Every browser starts with one of these words. "Opera/" is Opera Mini. */
    private static final Pattern BROWSER = Pattern.compile("^(Mozilla|Opera)/");

    /** Bots that also start like a browser. "Cubot" makes phones. */
    private static final Pattern BOT =
            Pattern.compile("(?<!cu)bot\\b|crawler|spider|preview|headless|\\+https?://", Pattern.CASE_INSENSITIVE);

    public static Browser of(HttpServletRequest request) {
        return from(request.getHeader(HttpHeaders.USER_AGENT));
    }

    /** A program that opens pages by itself, such as the preview of a chat app or a search engine. */
    public static boolean isBot(HttpServletRequest request) {
        String userAgent = request.getHeader(HttpHeaders.USER_AGENT);

        return userAgent == null
                || !BROWSER.matcher(userAgent).find()
                || BOT.matcher(userAgent).find();
    }

    /** @param userAgent the text that a browser sends about itself. May be null */
    static Browser from(String userAgent) {
        String text = userAgent == null ? "" : userAgent;

        return new Browser(firstName(BROWSERS, text), firstName(SYSTEMS, text));
    }

    private static String firstName(Mark[] marks, String userAgent) {
        return Arrays.stream(marks)
                .filter(mark -> mark.isIn(userAgent))
                .map(Mark::name)
                .findFirst()
                .orElse(null);
    }

    /** What a browser or a system writes in the text, and the name that people know. */
    private record Mark(String name, String... words) {

        boolean isIn(String userAgent) {
            return Arrays.stream(words).anyMatch(userAgent::contains);
        }
    }
}
