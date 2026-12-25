package com.veryplace.sharing;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/** What a user shares. A new kind comes together with its feature. */
@Getter
@RequiredArgsConstructor
public enum SharedItemKind {
    LINK(8);

    /** A longer code is harder to guess. Private things, such as files, need more than a link. */
    private final int codeLength;
}
