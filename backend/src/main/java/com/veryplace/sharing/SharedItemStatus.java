package com.veryplace.sharing;

/** Says if visitors can open a shared item, or why not. */
public enum SharedItemStatus {
    ACTIVE,
    TURNED_OFF,
    EXPIRED,
    USED_UP,

    /** By VeryPlace. The owner cannot change it. */
    BLOCKED
}
