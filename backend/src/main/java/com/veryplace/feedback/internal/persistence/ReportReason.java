package com.veryplace.feedback.internal.persistence;

/** Why somebody reports a shared item. The admin decides later if this is true. */
public enum ReportReason {
    SPAM,

    /** A page that tries to steal passwords or other information. */
    PHISHING,

    HARMFUL,

    /** Such as a private photo or a copied text. The details say what it is. */
    OTHER
}
