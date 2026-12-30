package com.veryplace.profiles.internal.service;

import com.veryplace.common.WebsiteAddress;
import java.util.Optional;
import java.util.regex.Pattern;

/** Reads what a user typed as the address of a link: a website or an email address. */
final class LinkAddresses {

    /** The database has the same limit. */
    private static final int MAX_LENGTH = 500;

    private static final String MAIL = "mailto:";

    /** Without signs such as "?" and "%", because they could add a subject or a second receiver to the email. */
    private static final Pattern EMAIL = Pattern.compile("[a-zA-Z0-9._+-]+@[a-zA-Z0-9-]+(\\.[a-zA-Z0-9-]+)+");

    private LinkAddresses() {}

    /** Empty when nobody could open it. */
    static Optional<String> read(String typed) {
        String address = typed.startsWith(MAIL) ? typed.substring(MAIL.length()) : typed;

        Optional<String> url = EMAIL.matcher(address).matches()
                ? Optional.of(MAIL + address)
                : WebsiteAddress.read(typed).map(WebsiteAddress::toString);

        return url.filter(found -> found.length() <= MAX_LENGTH);
    }
}
