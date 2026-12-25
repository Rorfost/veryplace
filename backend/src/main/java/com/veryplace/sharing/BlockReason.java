package com.veryplace.sharing;

/** Why VeryPlace stopped a shared item. */
public enum BlockReason {
    SPAM,

    /** A page that tries to steal passwords or other information. */
    PHISHING,

    HARMFUL
}
