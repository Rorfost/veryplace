package com.veryplace.account.internal.deletion;

import com.veryplace.account.SecurityEventKind;
import com.veryplace.account.errors.UserChangedException;
import com.veryplace.account.errors.UserNotFoundException;
import com.veryplace.account.internal.persistence.AccountEntity;
import com.veryplace.account.internal.persistence.AccountRepository;
import com.veryplace.account.internal.persistence.AccountRestoreEntity;
import com.veryplace.account.internal.persistence.AccountRestoreRepository;
import com.veryplace.account.internal.shared.EmailLink;
import com.veryplace.account.internal.shared.EmailLinkTokens;
import com.veryplace.account.internal.shared.SecurityHistory;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** Brings a deleted account back, with a link that we send to its email. */
@Service
@RequiredArgsConstructor
public class AccountRestoreService {

    private static final Duration TIME_BETWEEN_LINKS = Duration.ofMinutes(1);

    private final AccountRepository accounts;
    private final AccountRestoreRepository restores;
    private final SecurityHistory history;
    private final ApplicationEventPublisher events;

    /**
     * Sends a new link, because someone tried to use this deleted account. Does nothing when nobody can restore it
     * anymore.
     */
    @Transactional
    public void requestLink(UUID accountId) {
        events.publishEvent(new RestoreLinkRequested(accountId));
    }

    /** Brings back an account that the caller has locked, for a person who has proved that it is theirs. */
    @Transactional(propagation = Propagation.MANDATORY)
    public void restore(AccountEntity account) {
        UUID accountId = account.getId();

        account.restore();
        restores.deleteById(accountId);
        history.record(accountId, SecurityEventKind.ACCOUNT_RESTORED);
    }

    /** The admin brings the account back, also when it is blocked. Then it stays blocked. */
    @Transactional
    public void restoreByUs(UUID accountId) {
        AccountEntity account = accounts.findAndLockById(accountId).orElseThrow(UserNotFoundException::new);

        if (!account.isDeleted() || account.isGone()) {
            throw new UserChangedException();
        }

        account.restore();
        restores.deleteById(accountId);

        history.recordOurChange(accountId, SecurityEventKind.ACCOUNT_RESTORED_BY_US);
        events.publishEvent(new AccountRestoredByUs(accountId));
    }

    @Transactional
    public void restore(String token) {
        byte[] tokenHash = EmailLinkTokens.hash(token);
        UUID accountId = restores.findAccountIdByTokenHash(tokenHash).orElseThrow(InvalidRestoreLinkException::new);

        AccountEntity account = accounts.findAndLockById(accountId)
                .filter(AccountEntity::canBeRestored)
                .orElseThrow(InvalidRestoreLinkException::new);

        // Look at the link only after the lock, because another request may have used or replaced it.
        restores.findById(accountId)
                .filter(link -> link.accepts(tokenHash))
                .orElseThrow(InvalidRestoreLinkException::new);

        restore(account);
    }

    @Transactional(readOnly = true)
    boolean needsNewLink(UUID accountId) {
        return accounts.findById(accountId).filter(AccountEntity::canBeRestored).isPresent() && !hasNewLink(accountId);
    }

    /** Creates a new link. Empty when nobody can restore the account, or when it got a link less than a minute ago. */
    @Transactional
    Optional<RestoreLink> createLink(UUID accountId) {
        Optional<AccountEntity> account = accounts.findAndLockById(accountId).filter(AccountEntity::canBeRestored);

        if (account.isEmpty() || hasNewLink(accountId)) {
            return Optional.empty();
        }

        String token = EmailLinkTokens.create();
        Instant validUntil = account.get().getRestorableUntil();
        Duration lifetime = Duration.between(Instant.now(), validUntil);
        restores.save(new AccountRestoreEntity(accountId, EmailLinkTokens.hash(token), lifetime));

        return Optional.of(new RestoreLink(new EmailLink(account.get().getEmail(), token), validUntil));
    }

    private boolean hasNewLink(UUID accountId) {
        return restores.findById(accountId)
                .filter(link -> link.isYoungerThan(TIME_BETWEEN_LINKS))
                .isPresent();
    }
}
