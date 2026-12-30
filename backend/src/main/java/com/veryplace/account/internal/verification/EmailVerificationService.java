package com.veryplace.account.internal.verification;

import com.veryplace.account.errors.UserChangedException;
import com.veryplace.account.errors.UserNotFoundException;
import com.veryplace.account.internal.persistence.AccountEntity;
import com.veryplace.account.internal.persistence.AccountRepository;
import com.veryplace.account.internal.persistence.EmailVerificationEntity;
import com.veryplace.account.internal.persistence.EmailVerificationRepository;
import com.veryplace.account.internal.shared.EmailLink;
import com.veryplace.account.internal.shared.EmailLinkTokens;
import java.time.Duration;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.annotation.Async;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Confirms that the owner of an email address really signed up.
 *
 * <p>Every change locks the account row first. Otherwise a sign-up at the same moment could put a stranger's password
 * into an account that its owner is just confirming.
 */
@Service
@RequiredArgsConstructor
public class EmailVerificationService {

    private static final Duration LINK_LIFETIME = Duration.ofHours(24);
    private static final Duration TIME_BETWEEN_LINKS = Duration.ofMinutes(1);

    private final AccountRepository accounts;
    private final EmailVerificationRepository verifications;
    private final PasswordEncoder passwordEncoder;
    private final ApplicationEventPublisher events;

    /**
     * Sends a new link, but only when an account with this email waits for one.
     *
     * <p>Even the search runs in the background. Otherwise the time of the answer could show who has an account here.
     */
    @Async
    @Transactional
    public void requestNewLink(String email) {
        accounts.findByEmail(email)
                .filter(AccountEntity::isWaitingForVerification)
                .ifPresent(account -> events.publishEvent(new EmailVerificationRequested(account.getId())));
    }

    /** The admin sends the link again, for example because the first email did not arrive. */
    @Transactional
    public void sendLinkByUs(UUID accountId) {
        AccountEntity account = accounts.findById(accountId).orElseThrow(UserNotFoundException::new);

        if (!account.isWaitingForVerification()) {
            throw new UserChangedException();
        }

        events.publishEvent(new EmailVerificationRequested(accountId));
    }

    @Transactional(readOnly = true)
    boolean needsNewLink(UUID accountId) {
        return accounts.findById(accountId)
                        .filter(AccountEntity::isWaitingForVerification)
                        .isPresent()
                && !hasNewLink(accountId);
    }

    /** Creates a new link. Empty when the account needs none, or got one less than a minute ago. */
    @Transactional
    Optional<EmailLink> createLink(UUID accountId) {
        Optional<AccountEntity> account =
                accounts.findAndLockById(accountId).filter(AccountEntity::isWaitingForVerification);

        if (account.isEmpty() || hasNewLink(accountId)) {
            return Optional.empty();
        }

        String token = EmailLinkTokens.create();
        verifications.save(new EmailVerificationEntity(accountId, EmailLinkTokens.hash(token), LINK_LIFETIME));

        return Optional.of(new EmailLink(account.get().getEmail(), token));
    }

    /**
     * Needs the password too. Someone could sign up with another person's email and hope that this person opens the
     * link. The password proves that both are the same person.
     */
    @Transactional
    public void confirm(String token, String password) {
        byte[] tokenHash = EmailLinkTokens.hash(token);

        UUID accountId =
                verifications.findAccountIdByTokenHash(tokenHash).orElseThrow(InvalidVerificationLinkException::new);

        AccountEntity account = accounts.findAndLockById(accountId)
                .filter(AccountEntity::isWaitingForVerification)
                .orElseThrow(InvalidVerificationLinkException::new);

        // Look again after the lock, because another request may have used or replaced the link.
        EmailVerificationEntity verification = verifications
                .findById(accountId)
                .filter(link -> link.accepts(tokenHash))
                .orElseThrow(InvalidVerificationLinkException::new);

        if (!passwordEncoder.matches(password, account.getPasswordHash())) {
            throw new WrongPasswordException();
        }

        account.verifyEmail();
        verifications.delete(verification);
    }

    private boolean hasNewLink(UUID accountId) {
        return verifications
                .findById(accountId)
                .filter(link -> link.isYoungerThan(TIME_BETWEEN_LINKS))
                .isPresent();
    }
}
