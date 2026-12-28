package com.veryplace.sharing.internal.links;

import java.time.Instant;

/**
 * What we know about a website.
 *
 * @param checkAgainAt after this time, the answer is too old. Empty when we got no answer
 */
record WebsiteCheck(boolean isDangerous, Instant checkAgainAt) {

    static final WebsiteCheck NO_ANSWER = new WebsiteCheck(false, null);

    boolean hasAnswer() {
        return checkAgainAt != null;
    }
}
