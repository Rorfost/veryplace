package com.veryplace.files.internal.web;

import com.veryplace.common.ValidPassword;
import com.veryplace.sharing.AccessRules;
import com.veryplace.sharing.ShareName;
import jakarta.validation.constraints.Pattern;
import java.time.Instant;

/**
 * @param name the end of the link, such as "my-trip". Without it, the link gets only a code
 * @param expiresAt the link stops working at this time. Without it, the link has no end
 * @param password people need it to download the file. Without it, everyone with the link can download it
 * @param maxOpens the link stops working after so many downloads. Without it, there is no limit
 */
record ShareFileRequest(
        @Pattern(regexp = ShareName.FORMAT, message = ShareName.FORMAT_MESSAGE)
        String name,

        Instant expiresAt,
        @ValidPassword(optional = true) String password,
        Integer maxOpens) {

    ShareFileRequest {
        if (name != null) {
            name = ShareName.clean(name);
        }
    }

    AccessRules toRules() {
        return new AccessRules(expiresAt, password, maxOpens);
    }

    /** Leaves out the password, because this could appear in the logs. */
    @Override
    public String toString() {
        return "ShareFileRequest[hidden]";
    }
}
