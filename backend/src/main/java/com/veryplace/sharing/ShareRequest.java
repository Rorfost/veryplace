package com.veryplace.sharing;

import com.veryplace.common.ValidPassword;
import jakarta.validation.constraints.Pattern;
import java.time.Instant;

/**
 * The rules of a new link to something that exists already, such as a file or a note.
 *
 * @param name the end of the link, such as "my-guide". Without it, the link gets only a code
 * @param opensAt nobody can open the link before this time. Without it, the link works at once
 * @param expiresAt the link stops working at this time. Without it, the link has no end
 * @param password people need it to open the link. Without it, everyone with the link can open it
 * @param maxOpens the link stops working after so many opens. Without it, there is no limit
 */
public record ShareRequest(
        @Pattern(regexp = ShareName.FORMAT, message = ShareName.FORMAT_MESSAGE)
        String name,

        Instant opensAt,
        Instant expiresAt,
        @ValidPassword(optional = true) String password,
        Integer maxOpens) {

    public ShareRequest {
        if (name != null) {
            name = ShareName.clean(name);
        }
    }

    public AccessRules toRules() {
        return new AccessRules(opensAt, expiresAt, password, maxOpens);
    }

    /** Leaves out the password, because this could appear in the logs. */
    @Override
    public String toString() {
        return "ShareRequest[hidden]";
    }
}
