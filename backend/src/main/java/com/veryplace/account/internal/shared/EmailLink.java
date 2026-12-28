package com.veryplace.account.internal.shared;

/** A new link that we are about to send to this email address. */
public record EmailLink(String email, String token) {

    /** Leaves the code out, so it can never appear in the logs. */
    @Override
    public String toString() {
        return "EmailLink[hidden]";
    }
}
