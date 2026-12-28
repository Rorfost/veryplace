package com.veryplace.feedback;

/** What the admin decided about a reported item. */
public enum CaseDecision {
    /** Nobody can open the item anymore, and its owner cannot change that. */
    TURNED_OFF,

    NOTHING_WRONG,

    /** Turning it off was a mistake. */
    TURNED_ON,

    /** Its owner deleted the item before the admin decided. */
    ITEM_GONE
}
