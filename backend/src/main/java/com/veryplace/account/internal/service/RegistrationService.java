package com.veryplace.account.internal.service;

import com.veryplace.account.internal.persistence.AccountEntity;
import com.veryplace.account.internal.persistence.AccountRepository;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.authentication.password.CompromisedPasswordChecker;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

@Service
@RequiredArgsConstructor
public class RegistrationService {

    private final AccountRepository accounts;
    private final PasswordEncoder passwordEncoder;
    private final CompromisedPasswordChecker leakedPasswordChecker;
    private final ApplicationEventPublisher events;
    private final TransactionTemplate transaction;

    /**
     * Creates an account and sends a link to confirm the email.
     *
     * <p>The caller cannot see whether the email is already used. Otherwise anyone could find out who has an account
     * here. Only the owner of the email learns it, from the email that we send.
     */
    public void register(String email, String name, String password) {
        if (leakedPasswordChecker.check(password).isCompromised()) {
            throw new LeakedPasswordException();
        }

        // Always do this slow step. A faster answer would show that the email is already used.
        String passwordHash = passwordEncoder.encode(password);

        try {
            save(email, name, passwordHash);
        } catch (DataIntegrityViolationException exception) {
            // Another sign-up with this email was saved a moment ago. Now we can find that account.
            save(email, name, passwordHash);
        }
    }

    // The checks above are slow, so the transaction starts only here.
    private void save(String email, String name, String passwordHash) {
        transaction.executeWithoutResult(_ -> {
            Optional<AccountEntity> existing = accounts.findAndLockByEmail(email);

            if (existing.isEmpty()) {
                AccountEntity account = accounts.saveAndFlush(new AccountEntity(email, name, passwordHash));
                events.publishEvent(new EmailVerificationRequested(account.getId()));
            } else {
                signUpAgain(existing.get(), name, passwordHash);
            }
        });
    }

    private void signUpAgain(AccountEntity account, String name, String passwordHash) {
        if (account.isWaitingForVerification()) {
            // Nobody has proved that this email is theirs, so the newest sign-up wins.
            account.replaceSignUp(name, passwordHash);
            events.publishEvent(new EmailVerificationRequested(account.getId()));
        } else {
            events.publishEvent(new SignUpRepeated(account.getId()));
        }
    }
}
