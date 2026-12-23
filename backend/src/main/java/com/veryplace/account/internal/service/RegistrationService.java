package com.veryplace.account.internal.service;

import com.veryplace.account.internal.persistence.AccountEntity;
import com.veryplace.account.internal.persistence.AccountRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.authentication.password.CompromisedPasswordChecker;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class RegistrationService {

    private final AccountRepository accounts;
    private final PasswordEncoder passwordEncoder;
    private final CompromisedPasswordChecker leakedPasswordChecker;

    /**
     * Creates an account, or does nothing when the email is already used, also by a deleted account.
     *
     * <p>The caller cannot see the difference. Otherwise anyone could find out who has an account here.
     */
    public void register(String email, String name, String password) {
        if (leakedPasswordChecker.check(password).isCompromised()) {
            throw new LeakedPasswordException();
        }

        // Always do this slow step. A faster answer would show that the email is already used.
        String passwordHash = passwordEncoder.encode(password);

        if (accounts.findByEmail(email).isPresent()) {
            return;
        }

        try {
            accounts.saveAndFlush(new AccountEntity(email, name, passwordHash));
        } catch (DataIntegrityViolationException exception) {
            // Fine when another sign-up with this email was saved a moment ago: then this is also a used email.
            if (accounts.findByEmail(email).isEmpty()) {
                throw exception;
            }
        }
    }
}
