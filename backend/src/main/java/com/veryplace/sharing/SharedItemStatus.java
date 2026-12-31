package com.veryplace.sharing;

/** Says if visitors can open a shared item, or why not. */
public enum SharedItemStatus {
    ACTIVE,
    TURNED_OFF,
    /** The owner chose a day, and it did not come yet. */
    NOT_OPEN_YET,
    EXPIRED,
    USED_UP,

    /** By VeryPlace. The owner cannot change it. */
    BLOCKED
}
