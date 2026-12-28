package com.veryplace.bookmarks.internal.website;

import com.veryplace.common.UserInput;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.Charset;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;

/**
 * What a website says about itself. A stranger wrote it, so show it only as plain text.
 *
 * @param title empty when the page has none
 * @param description empty when the page has none
 */
public record PageDetails(String title, String description) {

    public static final PageDetails NONE = new PageDetails(null, null);

    /** The database has the same limit. */
    private static final int MAX_TITLE = 200;

    private static final int MAX_DESCRIPTION = 500;

    /** @param charset empty when only the page itself says it */
    static PageDetails read(byte[] content, Charset charset) throws IOException {
        Document page = Jsoup.parse(new ByteArrayInputStream(content), charset == null ? null : charset.name(), "");

        // The texts for links in other apps come first, because they leave out the name of the website.
        String title = firstOf(textOf(page, "meta[property=og:title]"), page.title());
        String description =
                firstOf(textOf(page, "meta[property=og:description]"), textOf(page, "meta[name=description]"));

        return new PageDetails(cut(title, MAX_TITLE), cut(description, MAX_DESCRIPTION));
    }

    private static String textOf(Document page, String selector) {
        return page.select(selector).attr("content");
    }

    private static String firstOf(String best, String other) {
        String text = UserInput.onOneLine(best);

        return text == null ? UserInput.onOneLine(other) : text;
    }

    private static String cut(String text, int max) {
        if (text == null || text.codePointCount(0, text.length()) <= max) {
            return text;
        }

        return text.substring(0, text.offsetByCodePoints(0, max - 1)).strip() + "…";
    }
}
