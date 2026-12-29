package com.veryplace.sharing;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/** What a user shares. A new kind comes together with its feature. */
@Getter
@RequiredArgsConstructor
public enum SharedItemKind {
    LINK(8),
    TEXT(22),
    SECRET(22),
    FILE(22),
    NOTE(22),
    COLLECTION(22);

    /**
     * A longer code is harder to guess. A short link has a short one, because people type it. Everything private needs 22
     * characters, which are as strong as a normal secret key.
     */
    private final int codeLength;
}
