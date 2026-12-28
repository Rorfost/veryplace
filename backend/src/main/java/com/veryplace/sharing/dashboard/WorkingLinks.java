package com.veryplace.sharing.dashboard;

import java.util.List;
import java.util.UUID;

/** The short links of a user that people can open now. */
public interface WorkingLinks {

    /** The newest one first. */
    List<WorkingLink> findNewest(UUID accountId, int max);
}
