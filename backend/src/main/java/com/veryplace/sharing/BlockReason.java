package com.veryplace.sharing;

/** Why VeryPlace stopped a shared item. */
public enum BlockReason {
    SPAM,

    /** A page that tries to steal passwords or other information. */
    PHISHING,

    HARMFUL,

    /** Google knows the website behind a link as dangerous. Only the automatic check sets it, and also removes it. */
    DANGEROUS_WEBSITE
}
