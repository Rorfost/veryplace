package com.veryplace.sharing.internal.persistence;

/** How a visitor sees a shared text. */
public enum TextFormat {
    /** Long lines continue on the next line. */
    PLAIN,

    /** All letters have the same width, and lines and spaces stay as they are. */
    CODE
}
