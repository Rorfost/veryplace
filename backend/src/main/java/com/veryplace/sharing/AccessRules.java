package com.veryplace.sharing;

import com.veryplace.common.ValidPassword;
import java.time.Instant;

/**
 * What the owner decides about a shared item. A rule that is {@code null} does not exist for this item.
 *
 * @param expiresAt the item stops working at this time, between 1 minute and 10 years from now
 * @param password people need it to open the item. Check it with {@link ValidPassword} first
 * @param maxOpens how often the item can be opened in total, between 1 and 1,000,000. Every open counts, also when the
 *     same person opens it again
 */
public record AccessRules(Instant expiresAt, String password, Integer maxOpens) {

    /** Leaves the password out, so it can never appear in the logs. */
    @Override
    public String toString() {
        return "AccessRules[expiresAt=%s, maxOpens=%s]".formatted(expiresAt, maxOpens);
    }
}
