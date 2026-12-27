package com.veryplace.account;

/** Why VeryPlace blocked an account. The database uses these names, so never change an old one. */
public enum AccountBlockReason {
    SPAM,

    /** The user tried to steal data from other people. */
    PHISHING,
    HARMFUL,

    /** Anything else that is against our rules. The admin has to write down what it was. */
    OTHER
}
