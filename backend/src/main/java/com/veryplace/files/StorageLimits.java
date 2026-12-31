package com.veryplace.files;

import java.util.UUID;

/** How much space the files of one user can have, for the module {@code admin}. */
public interface StorageLimits {

    /** @param maxBytes {@code null} for the same limit as everybody else */
    void change(UUID accountId, Long maxBytes);
}
