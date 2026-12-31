package com.veryplace.admin.internal.users;

import com.veryplace.account.AccountBlockReason;
import com.veryplace.account.AccountSecurity;
import com.veryplace.account.UserActions;
import com.veryplace.account.UserDirectory;
import com.veryplace.account.errors.WrongCurrentPasswordException;
import com.veryplace.admin.internal.history.AdminAction;
import com.veryplace.admin.internal.history.AdminHistory;
import com.veryplace.files.StorageLimits;
import com.veryplace.profiles.ReportedProfiles;
import com.veryplace.sharing.BlockReason;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.util.unit.DataSize;

/** Changes the account of a user for the admin. Every action goes through here, so none is missing in the history. */
@Service
@RequiredArgsConstructor
class UserActionService {

    private final UserActions users;
    private final AccountSecurity accounts;
    private final ReportedProfiles profiles;
    private final StorageLimits storageLimits;
    private final UserDirectory directory;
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
                    needsReason(request.action()) ? request.reason() : null,
                    noteOf(request),
                    request.action() == UserAction.REMOVE_USERNAME ? request.username() : null));
        });
    }

    private static boolean needsReason(UserAction action) {
        return action == UserAction.BLOCK || action == UserAction.STOP_PROFILE;
    }

    /** The history shows the new limit too, because the page of the user has only the last one. */
    private static String noteOf(CreateUserActionRequest request) {
        if (request.action() != UserAction.CHANGE_STORAGE_LIMIT) {
            return request.note();
        }

        Long bytes = request.storageLimitBytes();
        String limit = bytes == null
                ? "The same limit as everybody"
                : "New limit: %d MB".formatted(DataSize.ofBytes(bytes).toMegabytes());

        return request.note() == null ? limit : limit + ". " + request.note();
    }

    private static void checkThatNothingIsMissing(CreateUserActionRequest request) {
        boolean isComplete = switch (request.action()) {
            case LOG_OUT_DEVICE -> request.deviceId() != null;
            case REMOVE_USERNAME -> request.username() != null;
            case BLOCK ->
                request.reason() != null && (request.reason() != AccountBlockReason.OTHER || request.note() != null);
            // A profile has no "other" reason, because its owner reads the reason.
            case STOP_PROFILE -> request.reason() != null && request.reason() != AccountBlockReason.OTHER;
            case DELETE, DELETE_FOR_GOOD -> request.note() != null;
            case LOG_OUT_EVERYWHERE,
                    SEND_PASSWORD_RESET,
                    SEND_CONFIRMATION,
                    REMOVE_PHOTO,
                    ALLOW_PROFILE,
                    CHANGE_STORAGE_LIMIT,
                    UNBLOCK,
                    RESTORE -> true;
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
            case SEND_CONFIRMATION -> users.sendConfirmation(accountId);
            case STOP_PROFILE ->
                profiles.block(accountId, BlockReason.valueOf(request.reason().name()));
            case ALLOW_PROFILE -> profiles.unblock(accountId);
            case CHANGE_STORAGE_LIMIT -> changeStorageLimit(accountId, request.storageLimitBytes());
            case BLOCK -> users.block(accountId, request.reason());
            case UNBLOCK -> users.unblock(accountId);
            case DELETE -> users.delete(accountId);
            case RESTORE -> users.restore(accountId);
            case DELETE_FOR_GOOD -> users.deleteForGood(accountId);
        }
    }

    private void changeStorageLimit(UUID accountId, Long maxBytes) {
        // An unknown user gives a clear error.
        directory.find(accountId);
        storageLimits.change(accountId, maxBytes);
    }
}
