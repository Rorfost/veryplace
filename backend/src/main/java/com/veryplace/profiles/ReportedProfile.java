package com.veryplace.profiles;

import com.veryplace.sharing.BlockReason;
import com.veryplace.sharing.SharedItemStatus;
import java.util.UUID;

/**
 * @param path the address with the current username, such as "/u/raj". Empty when the user has no username now
 * @param status what visitors get now. Never EXPIRED or USED_UP, because a profile has no such rules
 * @param blockReason empty when VeryPlace did not stop it
 */
public record ReportedProfile(UUID accountId, String path, SharedItemStatus status, BlockReason blockReason) {}
