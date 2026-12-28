package com.veryplace.common;

import jakarta.servlet.http.HttpServletRequest;
import java.util.UUID;

/**
 * Says who may use the addresses below {@code /api/v1/admin}. The module {@code admin} answers it, and our security rules
 * ask it before every request to one of these addresses.
 */
public interface AdminAccess {

    /** Always false while no admin is set. */
    boolean isAdmin(UUID accountId);

    /**
     * True when the admin area is open in this browser. Ask {@link #isAdmin} first.
     *
     * <p>This counts as a use, so the area stays open for longer.
     */
    boolean isUnlocked(HttpServletRequest request);
}
