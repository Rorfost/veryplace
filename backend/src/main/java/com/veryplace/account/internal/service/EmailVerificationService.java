package com.veryplace.account.internal.service;

import com.veryplace.account.internal.persistence.AccountEntity;
import com.veryplace.account.internal.persistence.AccountRepository;
import com.veryplace.account.internal.persistence.EmailVerificationEntity;
import com.veryplace.account.internal.persistence.EmailVerificationRepository;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.Base64;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.annotation.Async;
import org.springframework.security.crypto.keygen.Base64StringKeyGenerator;
import org.springframework.security.crypto.keygen.StringKeyGenerator;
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

    private static final int TOKEN_BYTES = 32;
    private static final Duration LINK_LIFETIME = Duration.ofHours(24);
    private static final Duration TIME_BETWEEN_LINKS = Duration.ofMinutes(1);

    private final StringKeyGenerator tokens =
            new Base64StringKeyGenerator(Base64.getUrlEncoder().withoutPadding(), TOKEN_BYTES);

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

    /** Creates the code for a new link. Empty when the account needs none, or got one less than a minute ago. */
    @Transactional
    Optional<VerificationToken> createToken(UUID accountId) {
        Optional<AccountEntity> account =
                accounts.findAndLockById(accountId).filter(AccountEntity::isWaitingForVerification);

        if (account.isEmpty() || hasNewLink(accountId)) {
            return Optional.empty();
        }

        String token = tokens.generateKey();
        verifications.save(new EmailVerificationEntity(accountId, hash(token), LINK_LIFETIME));

        return Optional.of(new VerificationToken(account.get().getEmail(), token));
    }

    /**
     * Needs the password too. Someone could sign up with another person's email and hope that this person opens the
     * link. The password proves that both are the same person.
     */
    @Transactional
    public void confirm(String token, String password) {
        byte[] tokenHash = hash(token);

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

    // A fast hash is enough here, because nobody can guess 32 random bytes.
    private static byte[] hash(String token) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(exception);
        }
    }

    record VerificationToken(String email, String token) {

        /** Leaves the code out, so it can never appear in the logs. */
        @Override
        public String toString() {
            return "VerificationToken[hidden]";
        }
    }
}
