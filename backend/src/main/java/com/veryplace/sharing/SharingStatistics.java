package com.veryplace.sharing;

import java.time.Instant;

/** The numbers of everything that people share, for the module {@code admin}. */
public interface SharingStatistics {

    /** @param since from when on something is new */
    SharingNumbers count(Instant since);
}
