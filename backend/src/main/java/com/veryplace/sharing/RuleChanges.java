package com.veryplace.sharing;

import com.veryplace.common.ValidPassword;
import java.time.Instant;
import java.util.Optional;

/**
 * What the owner changes about a shared item. A field that is {@code null} stays the same, and an empty one removes the
 * rule.
 *
 * @param name the new end of the link. The old one stops at once. Clean it with {@link ShareName} first
 * @param password check it with {@link ValidPassword} first
 * @param maxOpens the opens from before still count
 * @param turnedOff true stops the item at once. The other rules still count after the owner turns it on again
 */
public record RuleChanges(
        Optional<String> name,
        Optional<Instant> expiresAt,
        Optional<String> password,
        Optional<Integer> maxOpens,
        Boolean turnedOff) {

    /** Leaves the password out, so it can never appear in the logs. */
    @Override
    public String toString() {
        return "RuleChanges[hidden]";
    }
}
