package com.veryplace.admin.internal.users;

import com.veryplace.account.AccountBlockReason;
import com.veryplace.account.AccountSecurity;
import com.veryplace.account.UserActions;
import com.veryplace.account.errors.WrongCurrentPasswordException;
import com.veryplace.admin.internal.history.AdminAction;
import com.veryplace.admin.internal.history.AdminHistory;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

/** Changes the account of a user for the admin. Every action goes through here, so none is missing in the history. */
@Service
@RequiredArgsConstructor
class UserActionService {

    private final UserActions users;
    private final AccountSecurity accounts;
    private final AdminHistory history;
    private final TransactionTemplate transaction;

    void act(UUID adminId, UUID accountId, CreateUserActionRequest request) {
        if (accountId.equals(adminId)) {
            throw new OwnAccountException();
        }

        checkThatNothingIsMissing(request);

        // Slow, so it is outside the transaction.
        if (request.action().needsPassword() && !accounts.isCurrentPassword(adminId, request.currentPassword())) {
            throw new WrongCurrentPasswordException();
        }

        transaction.executeWithoutResult(_ -> {
            change(accountId, request);
            history.record(AdminAction.aboutUser(
                    adminId,
                    request.action().nameInTheHistory(),
                    accountId,
                    request.action() == UserAction.BLOCK ? request.reason() : null,
                    request.note(),
                    request.action() == UserAction.REMOVE_USERNAME ? request.username() : null));
        });
    }

    private static void checkThatNothingIsMissing(CreateUserActionRequest request) {
        boolean isComplete = switch (request.action()) {
            case LOG_OUT_DEVICE -> request.deviceId() != null;
            case REMOVE_USERNAME -> request.username() != null;
            case BLOCK ->
                request.reason() != null && (request.reason() != AccountBlockReason.OTHER || request.note() != null);
            case DELETE, DELETE_FOR_GOOD -> request.note() != null;
            case LOG_OUT_EVERYWHERE, SEND_PASSWORD_RESET, REMOVE_PHOTO, UNBLOCK, RESTORE -> true;
        };

        boolean isPasswordMissing = request.action().needsPassword() && request.currentPassword() == null;

        if (!isComplete || isPasswordMissing) {
            throw new ActionIncompleteException();
        }
    }

    private void change(UUID accountId, CreateUserActionRequest request) {
        switch (request.action()) {
            case LOG_OUT_DEVICE -> users.logOutDevice(accountId, request.deviceId());
            case LOG_OUT_EVERYWHERE -> users.logOutEverywhere(accountId);
            case SEND_PASSWORD_RESET -> users.sendPasswordReset(accountId);
            case REMOVE_USERNAME -> users.banUsername(accountId, request.username());
            case REMOVE_PHOTO -> users.removePhoto(accountId);
            case BLOCK -> users.block(accountId, request.reason());
            case UNBLOCK -> users.unblock(accountId);
            case DELETE -> users.delete(accountId);
            case RESTORE -> users.restore(accountId);
            case DELETE_FOR_GOOD -> users.deleteForGood(accountId);
        }
    }
}
