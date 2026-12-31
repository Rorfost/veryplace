package com.veryplace.account.internal.google;

import com.veryplace.account.SecurityEventKind;
import com.veryplace.account.internal.deletion.AccountRestoreService;
import com.veryplace.account.internal.persistence.AccountEntity;
import com.veryplace.account.internal.persistence.AccountRepository;
import com.veryplace.account.internal.persistence.EmailVerificationRepository;
import com.veryplace.account.internal.shared.SecurityHistory;
import com.veryplace.controls.AppSwitch;
import com.veryplace.controls.AppSwitches;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

/** Decides which account belongs to a person who logged in with Google. */
@Service
@RequiredArgsConstructor
class GoogleLoginService {

    private final AccountRepository accounts;
    private final EmailVerificationRepository verifications;
    private final AccountRestoreService restores;
    private final SecurityHistory history;
    private final ApplicationEventPublisher events;
    private final TransactionTemplate transaction;
    private final AppSwitches switches;

    /**
     * Returns the ID of the account, and creates one at the first login.
     *
     * @throws GoogleLoginException when this person may not log in this way
     */
    public UUID findOrCreateAccount(GoogleUser user) {
        AccountEntity account;

        try {
            account = findOrCreate(user);
        } catch (DataIntegrityViolationException exception) {
            // Another request with this email or Google ID was saved a moment ago. Now we can find that account.
            account = findOrCreate(user);
        }

        if (account.isBlocked()) {
            throw new GoogleLoginException(GoogleLoginProblem.ACCOUNT_BLOCKED);
        }

        // Only here, because an error inside the transaction would also stop the email.
        if (account.isDeleted()) {
            restores.requestLink(account.getId());
            throw new GoogleLoginException(GoogleLoginProblem.ACCOUNT_DELETED);
        }

        return account.getId();
    }

    private AccountEntity findOrCreate(GoogleUser user) {
        return transaction.execute(_ -> {
            AccountEntity account =
                    accounts.findByGoogleId(user.id()).orElseGet(() -> connectAccountWithSameEmail(user));

            if (account.isUsable()) {
                history.record(account.getId(), SecurityEventKind.LOGGED_IN_WITH_GOOGLE);
            }

            return account;
        });
    }

    private AccountEntity connectAccountWithSameEmail(GoogleUser user) {
        if (!user.isEmailVerified()) {
            throw new GoogleLoginException(GoogleLoginProblem.GOOGLE_EMAIL_NOT_VERIFIED);
        }

        Optional<AccountEntity> existing = accounts.findAndLockByEmail(user.email());

        if (existing.isEmpty()) {
            return createAccount(user);
        }

        AccountEntity account = existing.get();

        // A deleted or blocked account does not change. Or another request of the same user connected this one a moment
        // ago.
        if (!account.isUsable() || user.id().equals(account.getGoogleId())) {
            return account;
        }

        if (account.isWaitingForVerification()) {
            account.confirmWithGoogle(user.id(), user.accountName());
            // The email is confirmed now, so an older link for that has no use.
            verifications.deleteById(account.getId());
        } else {
            addGoogleLogin(account, user);
        }

        return account;
    }

    private AccountEntity createAccount(GoogleUser user) {
        if (!switches.isOn(AppSwitch.SIGN_UP)) {
            throw new GoogleLoginException(GoogleLoginProblem.SIGN_UP_OFF);
        }

        AccountEntity account = new AccountEntity(user.email(), user.accountName(), null);
        account.confirmWithGoogle(user.id(), user.accountName());

        return accounts.saveAndFlush(account);
    }

    private void addGoogleLogin(AccountEntity account, GoogleUser user) {
        if (account.getGoogleId() != null) {
            throw new GoogleLoginException(GoogleLoginProblem.OTHER_GOOGLE_ACCOUNT);
        }

        if (!user.surelyOwnsEmail()) {
            throw new GoogleLoginException(GoogleLoginProblem.PASSWORD_LOGIN_NEEDED);
        }

        account.connectGoogle(user.id());
        history.record(account.getId(), SecurityEventKind.GOOGLE_CONNECTED);
        events.publishEvent(new GoogleLoginAdded(account.getId()));
    }
}
