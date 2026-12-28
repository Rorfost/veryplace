package com.veryplace.account;

import java.time.Instant;
import java.util.Collection;
import java.util.Map;
import java.util.UUID;

/**
 * When users saved or shared something for the first time in one module. So we can count the new users who really use
 * VeryPlace. Every module where users save something needs one, and most of them can extend {@link TableFirstItems}.
 */
public interface FirstItems {

    /** Leaves out users who have nothing here. An item in the trash counts too. */
    Map<UUID, Instant> findTimes(Collection<UUID> accountIds);
}
