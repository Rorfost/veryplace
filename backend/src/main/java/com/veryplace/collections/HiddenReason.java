package com.veryplace.collections;

/** Why visitors of a shared collection do not get a thing, although its owner shares the collection. Only the owner reads it. */
public enum HiddenReason {
    /** A file that can run on a device, such as "setup.exe". */
    PROGRAM,
    /** VeryPlace stopped this thing before. */
    BLOCKED,
    DANGEROUS_WEBSITE,
    /** The own link of a short link or a text does not work now. */
    LINK_CLOSED,
    /** A new account shows only some websites, because spam often comes from new accounts. */
    NEW_ACCOUNT
}
