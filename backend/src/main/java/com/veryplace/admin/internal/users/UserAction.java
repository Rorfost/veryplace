package com.veryplace.admin.internal.users;

import com.veryplace.admin.internal.history.AdminActionKind;
import lombok.RequiredArgsConstructor;

/** What the admin can do with the account of a user. */
@RequiredArgsConstructor
enum UserAction {
    LOG_OUT_DEVICE(AdminActionKind.DEVICE_LOGGED_OUT, false),
    LOG_OUT_EVERYWHERE(AdminActionKind.ALL_DEVICES_LOGGED_OUT, false),
    SEND_PASSWORD_RESET(AdminActionKind.PASSWORD_RESET_SENT, false),
    REMOVE_USERNAME(AdminActionKind.USERNAME_REMOVED, false),
    REMOVE_PHOTO(AdminActionKind.PHOTO_REMOVED, false),
    SEND_CONFIRMATION(AdminActionKind.CONFIRMATION_SENT, false),
    STOP_PROFILE(AdminActionKind.PROFILE_STOPPED, false),
    ALLOW_PROFILE(AdminActionKind.PROFILE_ALLOWED, false),
    CHANGE_STORAGE_LIMIT(AdminActionKind.STORAGE_LIMIT_CHANGED, false),
    BLOCK(AdminActionKind.USER_BLOCKED, true),
    UNBLOCK(AdminActionKind.USER_UNBLOCKED, false),
    DELETE(AdminActionKind.USER_DELETED, true),
    RESTORE(AdminActionKind.USER_RESTORED, false),
    DELETE_FOR_GOOD(AdminActionKind.USER_DELETED_FOR_GOOD, true);

    private final AdminActionKind nameInTheHistory;

    /** These hurt the user most, so nobody may do them on an open laptop. */
    private final boolean needsPassword;

    AdminActionKind nameInTheHistory() {
        return nameInTheHistory;
    }

    boolean needsPassword() {
        return needsPassword;
    }
}
