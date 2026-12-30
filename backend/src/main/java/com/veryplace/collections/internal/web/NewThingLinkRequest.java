package com.veryplace.collections.internal.web;

import com.veryplace.common.UserInput;
import com.veryplace.common.ValidPassword;
import com.veryplace.sharing.AccessRules;
import com.veryplace.sharing.ShareName;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Instant;

/** @param label only for the owner, such as "For my class" */
record NewThingLinkRequest(
        @Size(max = LABEL_LENGTH, message = LABEL_MESSAGE) String label,

        @Pattern(regexp = ShareName.FORMAT, message = ShareName.FORMAT_MESSAGE)
        String name,

        Instant opensAt,
        Instant expiresAt,
        @ValidPassword(optional = true) String password,
        Integer maxOpens) {

    static final int LABEL_LENGTH = 60;
    static final String LABEL_MESSAGE = "must have at most 60 characters";

    NewThingLinkRequest {
        label = UserInput.onOneLine(label);

        if (name != null) {
            name = ShareName.clean(name);
        }
    }

    AccessRules toRules() {
        return new AccessRules(opensAt, expiresAt, password, maxOpens);
    }

    /** Leaves out the password, because this could appear in the logs. */
    @Override
    public String toString() {
        return "NewThingLinkRequest[hidden]";
    }
}
