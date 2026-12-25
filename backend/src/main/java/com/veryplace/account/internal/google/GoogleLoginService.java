package com.veryplace.account.internal.google;

import com.veryplace.account.internal.persistence.AccountEntity;
import com.veryplace.account.internal.persistence.AccountRepository;
import com.veryplace.account.internal.persistence.EmailVerificationRepository;
import com.veryplace.account.internal.persistence.SecurityEventKind;
import com.veryplace.account.internal.shared.SecurityHistory;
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
    private final SecurityHistory history;
    private final ApplicationEventPublisher events;
    private final TransactionTemplate transaction;

    /**
     * Returns the ID of the account, and creates one at the first login.
     *
     * @throws GoogleLoginException when this person may not log in this way
     */
    public UUID findOrCreateAccount(GoogleUser user) {
        try {
            return findOrCreate(user);
        } catch (DataIntegrityViolationException exception) {
            // Another request with this email or Google ID was saved a moment ago. Now we can find that account.
            return findOrCreate(user);
        }
    }

    private UUID findOrCreate(GoogleUser user) {
        return transaction.execute(_ -> {
            AccountEntity account =
                    accounts.findByGoogleId(user.id()).orElseGet(() -> connectAccountWithSameEmail(user));

            if (account.isDeleted()) {
                throw new GoogleLoginException(GoogleLoginProblem.ACCOUNT_DELETED);
            }

            history.record(account.getId(), SecurityEventKind.LOGGED_IN_WITH_GOOGLE);

            return account.getId();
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

        if (account.isDeleted()) {
            throw new GoogleLoginException(GoogleLoginProblem.ACCOUNT_DELETED);
        }

        // Another request of the same user connected it while we waited for the lock.
        if (user.id().equals(account.getGoogleId())) {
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
