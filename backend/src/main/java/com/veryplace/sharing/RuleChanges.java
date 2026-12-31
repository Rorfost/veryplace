package com.veryplace.sharing;

import com.veryplace.common.ValidPassword;
import java.time.Instant;
import java.util.Optional;

/**
 * What the owner changes about a shared item. A field that is {@code null} stays the same, and an empty one removes the
 * rule.
 *
 * @param name the new end of the link. The old one stops at once. Clean it with {@link ShareName} first
 * @param opensAt before the end date
 * @param password check it with {@link ValidPassword} first
 * @param maxOpens the opens from before still count
 * @param turnedOff true stops the item at once. The other rules still count after the owner turns it on again
 * @param visitorsCanEdit true lets everybody edit who has the link and a login. Only for notes and collections
 * @param label what the owner calls this link, on one line
 */
public record RuleChanges(
        Optional<String> name,
        Optional<Instant> opensAt,
        Optional<Instant> expiresAt,
        Optional<String> password,
        Optional<Integer> maxOpens,
        Boolean turnedOff,
        Boolean visitorsCanEdit,
        Optional<String> label) {

    /** Only turns the link off or on again. */
    public static RuleChanges turnOff(boolean isOff) {
        return new RuleChanges(null, null, null, null, isOff);
    }

    /** For everything that visitors can only view. */
    public RuleChanges(
            Optional<String> name,
            Optional<Instant> expiresAt,
            Optional<String> password,
            Optional<Integer> maxOpens,
            Boolean turnedOff) {
        this(name, null, expiresAt, password, maxOpens, turnedOff, null, null);
    }

    /** Leaves the password out, so it can never appear in the logs. */
    @Override
    public String toString() {
        return "RuleChanges[hidden]";
    }
}
