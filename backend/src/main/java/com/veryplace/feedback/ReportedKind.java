package com.veryplace.feedback;

import com.veryplace.sharing.SharedItemKind;

/** What people can report. The database and the API use these names, so never change an old one. */
public enum ReportedKind {
    LINK,
    TEXT,
    SECRET,
    FILE,
    NOTE,
    COLLECTION,

    /** The public page of a user. */
    PROFILE;

    public static ReportedKind of(SharedItemKind kind) {
        return valueOf(kind.name());
    }
}
