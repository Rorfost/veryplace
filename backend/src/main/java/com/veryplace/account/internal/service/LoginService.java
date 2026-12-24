package com.veryplace.account.internal.service;

import com.veryplace.account.internal.persistence.AccountEntity;
import com.veryplace.account.internal.persistence.AccountRepository;
import java.util.Optional;
import java.util.UUID;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class LoginService {

    private final AccountRepository accounts;
    private final PasswordEncoder passwordEncoder;
    private final String hashOfNobody;

    LoginService(AccountRepository accounts, PasswordEncoder passwordEncoder) {
        this.accounts = accounts;
        this.passwordEncoder = passwordEncoder;
        this.hashOfNobody = passwordEncoder.encode(UUID.randomUUID().toString());
    }

    /**
     * Checks the email and password, and returns the ID of the account.
     *
     * <p>The caller cannot see whether the email or the password was wrong. Otherwise anyone could find out who has an
     * account here.
     */
    public UUID checkPassword(String email, String password) {
        Optional<AccountEntity> account = accounts.findByEmail(email).filter(LoginService::hasPasswordLogin);

        // Always do this slow step. A faster answer would show that nobody has an account with this email.
        String passwordHash = account.map(AccountEntity::getPasswordHash).orElse(hashOfNobody);
        boolean isCorrect = passwordEncoder.matches(password, passwordHash);

        if (account.isEmpty() || !isCorrect) {
            throw new WrongLoginException();
        }

        // Only after the password. Otherwise this error would show that someone signed up with this email.
        if (account.get().isWaitingForVerification()) {
            throw new EmailNotConfirmedException();
        }

        return account.get().getId();
    }

    /** False for a deleted account, and for people who only log in with Google. */
    private static boolean hasPasswordLogin(AccountEntity account) {
        return account.getDeletedAt() == null && account.getPasswordHash() != null;
    }
}
