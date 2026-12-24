package com.veryplace.account.internal.shared;

import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.password.CompromisedPasswordChecker;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/** Use it everywhere a user chooses a new password. */
@Component
@RequiredArgsConstructor
public class NewPasswords {

    private final CompromisedPasswordChecker leakedPasswordChecker;
    private final PasswordEncoder passwordEncoder;

    /** Refuses a leaked password. This is slow, so call it before a transaction starts. */
    public String checkAndHash(String password) {
        if (leakedPasswordChecker.check(password).isCompromised()) {
            throw new LeakedPasswordException();
        }

        return passwordEncoder.encode(password);
    }
}
