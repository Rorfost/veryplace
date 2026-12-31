package com.veryplace.account.internal;

import com.veryplace.account.AccountBlockReason;
import com.veryplace.account.UserActions;
import com.veryplace.account.internal.block.AccountBlockService;
import com.veryplace.account.internal.deletion.AccountDeletionService;
import com.veryplace.account.internal.deletion.AccountRestoreService;
import com.veryplace.account.internal.passwordreset.PasswordResetService;
import com.veryplace.account.internal.photo.PhotoService;
import com.veryplace.account.internal.removal.AccountRemovalService;
import com.veryplace.account.internal.sessions.SessionService;
import com.veryplace.account.internal.username.UsernameService;
import com.veryplace.account.internal.verification.EmailVerificationService;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** Each feature has its own part of this work, next to what users do themselves. */
@Service
@RequiredArgsConstructor
class DefaultUserActions implements UserActions {

    private final SessionService sessions;
    private final PasswordResetService passwordResets;
    private final EmailVerificationService verifications;
    private final AccountBlockService blocks;
    private final UsernameService usernames;
    private final PhotoService photos;
    private final AccountDeletionService deletions;
    private final AccountRestoreService restores;
    private final AccountRemovalService removals;

    @Override
    public void logOutDevice(UUID accountId, UUID sessionId) {
        sessions.logOutDeviceByUs(accountId, sessionId);
    }

    @Override
    public void logOutEverywhere(UUID accountId) {
        sessions.logOutEverywhereByUs(accountId);
    }

    @Override
    public void sendPasswordReset(UUID accountId) {
        passwordResets.sendLinkByUs(accountId);
    }

    @Override
    public void sendConfirmation(UUID accountId) {
        verifications.sendLinkByUs(accountId);
    }

    @Override
    public void block(UUID accountId, AccountBlockReason reason) {
        blocks.block(accountId, reason);
    }

    @Override
    public void unblock(UUID accountId) {
        blocks.unblock(accountId);
    }

    @Override
    public void banUsername(UUID accountId, String username) {
        usernames.ban(accountId, username);
    }

    @Override
    public void removePhoto(UUID accountId) {
        photos.removeByUs(accountId);
    }

    @Override
    public void delete(UUID accountId) {
        deletions.deleteByUs(accountId);
    }

    @Override
    public void restore(UUID accountId) {
        restores.restoreByUs(accountId);
    }

    @Override
    public void deleteForGood(UUID accountId) {
        removals.removeByUs(accountId);
    }
}
