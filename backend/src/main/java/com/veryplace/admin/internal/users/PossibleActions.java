package com.veryplace.admin.internal.users;

import com.veryplace.account.UserDetails;
import java.time.Instant;
import java.util.List;
import java.util.stream.Stream;

/** Which buttons the page of a user has. The account itself checks every action again. */
final class PossibleActions {

    private PossibleActions() {}

    static List<UserAction> find(UserDetails account, boolean isLoggedIn) {
        return Stream.of(UserAction.values())
                .filter(action -> isPossible(action, account, isLoggedIn))
                .toList();
    }

    private static boolean isPossible(UserAction action, UserDetails account, boolean isLoggedIn) {
        boolean isDeleted = account.deletedAt() != null;
        boolean isBlocked = account.blockedAt() != null;

        // Only our job still has to remove it.
        if (isDeleted && Instant.now().isAfter(account.restorableUntil())) {
            return false;
        }

        return switch (action) {
            case LOG_OUT_DEVICE, LOG_OUT_EVERYWHERE -> isLoggedIn;
            case SEND_PASSWORD_RESET -> !isDeleted && !isBlocked;
            case REMOVE_USERNAME ->
                account.user().username() != null || !account.oldUsernames().isEmpty();
            case REMOVE_PHOTO -> account.hasPhoto();
            case BLOCK -> !isBlocked && account.isEmailConfirmed();
            case UNBLOCK -> isBlocked;
            case DELETE -> !isDeleted;
            case RESTORE, DELETE_FOR_GOOD -> isDeleted;
        };
    }
}
