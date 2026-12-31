package com.veryplace.visits;

/** The part of VeryPlace that a visitor saw first. Never the page itself, because its address can be a private link. */
public enum VisitArea {
    HOME,

    /** Something that somebody shared. */
    SHARED,

    PROFILE,

    /** Log in, sign up and the pages for a forgotten password. */
    LOGIN,

    /** The pages of a user who is logged in. */
    APP,
    OTHER
}
