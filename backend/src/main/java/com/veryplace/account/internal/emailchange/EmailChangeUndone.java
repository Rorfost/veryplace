package com.veryplace.account.internal.emailchange;

/** The old email is back. The address that the account lost should know about it. */
record EmailChangeUndone(String removedEmail) {

    /** Leaves the address out, so it can never appear in the logs. */
    @Override
    public String toString() {
        return "EmailChangeUndone[hidden]";
    }
}
