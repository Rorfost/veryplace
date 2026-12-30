package com.veryplace.admin.internal.usernames;

import com.veryplace.account.BannedUsernames;
import com.veryplace.admin.internal.history.AdminAction;
import com.veryplace.admin.internal.history.AdminActionKind;
import com.veryplace.admin.internal.history.AdminHistory;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Saves each change in the history too. */
@Service
@RequiredArgsConstructor
class BannedUsernameService {

    private final BannedUsernames usernames;
    private final AdminHistory history;

    @Transactional
    public void ban(UUID adminId, String username) {
        usernames.ban(username);
        history.record(AdminAction.aboutUsername(adminId, AdminActionKind.USERNAME_BANNED, username));
    }

    @Transactional
    public void allow(UUID adminId, String username) {
        usernames.allow(username);
        history.record(AdminAction.aboutUsername(adminId, AdminActionKind.USERNAME_ALLOWED, username));
    }
}
