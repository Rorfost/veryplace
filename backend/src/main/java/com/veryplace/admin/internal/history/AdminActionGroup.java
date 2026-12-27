package com.veryplace.admin.internal.history;

import java.util.EnumSet;
import java.util.Set;

/** The admin opens many pages, so the few real changes have their own list. */
enum AdminActionGroup {
    /** What the admin changed. */
    CHANGES,

    /** Whose page the admin opened. */
    VIEWS;

    private static final Set<AdminActionKind> VIEW_KINDS = EnumSet.of(AdminActionKind.USER_OPENED);
    private static final Set<AdminActionKind> CHANGE_KINDS = EnumSet.complementOf(EnumSet.copyOf(VIEW_KINDS));

    Set<AdminActionKind> kinds() {
        return this == VIEWS ? VIEW_KINDS : CHANGE_KINDS;
    }
}
