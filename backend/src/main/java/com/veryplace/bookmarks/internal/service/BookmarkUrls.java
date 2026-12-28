package com.veryplace.bookmarks.internal.service;

import com.veryplace.common.WebsiteAddress;

/** Writes the address of a bookmark in one way only. So we notice when a user saves the same website again. */
final class BookmarkUrls {

    private BookmarkUrls() {}

    /** @param typed may start without "https://" */
    static String clean(String typed) {
        refuseLongerThanAllowed(typed);

        WebsiteAddress website = WebsiteAddress.read(typed).orElseThrow(InvalidBookmarkAddressException::new);

        // "https://example.com" and "https://example.com/" are the same page.
        String slash = website.rest().startsWith("/") ? "" : "/";
        String url = website.origin() + slash + website.rest();

        refuseLongerThanAllowed(url);

        return url;
    }

    private static void refuseLongerThanAllowed(String url) {
        if (url.length() > WebsiteAddress.MAX_LENGTH) {
            throw new BookmarkAddressTooLongException();
        }
    }
}
