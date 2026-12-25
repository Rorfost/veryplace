package com.veryplace.account.internal.login;

import com.veryplace.account.internal.deletion.AccountRestoreService;
import com.veryplace.account.internal.persistence.AccountEntity;
import com.veryplace.account.internal.persistence.AccountRepository;
import java.util.Optional;
import java.util.UUID;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
class LoginService {

    private final AccountRepository accounts;
    private final PasswordEncoder passwordEncoder;
    private final AccountRestoreService restores;
    private final String hashOfNobody;

    LoginService(AccountRepository accounts, PasswordEncoder passwordEncoder, AccountRestoreService restores) {
        this.accounts = accounts;
        this.passwordEncoder = passwordEncoder;
        this.restores = restores;
        this.hashOfNobody = passwordEncoder.encode(UUID.randomUUID().toString());
    }

    /**
     * Checks the email and password, and returns the ID of the account.
     *
     * <p>The caller cannot see whether the email or the password was wrong. Otherwise anyone could find out who has an
     * account here.
     */
    public UUID checkPassword(String email, String password) {
        Optional<AccountEntity> found = accounts.findByEmail(email).filter(LoginService::hasPasswordLogin);

        // Always do this slow step. A faster answer would show that nobody has an account with this email.
        String passwordHash = found.map(AccountEntity::getPasswordHash).orElse(hashOfNobody);
        boolean isCorrect = passwordEncoder.matches(password, passwordHash);

        if (found.isEmpty() || !isCorrect) {
            throw new WrongLoginException();
        }

        AccountEntity account = found.get();

        // These two only after the password. Otherwise they would show that someone has an account with this email.
        if (account.isDeleted()) {
            restores.requestLink(account.getId());
            throw new AccountCanBeRestoredException();
        }

        if (account.isWaitingForVerification()) {
            throw new EmailNotConfirmedException();
        }

        return account.getId();
    }

    /** False for people who only log in with Google, and for a deleted account that nobody can restore anymore. */
    private static boolean hasPasswordLogin(AccountEntity account) {
        return account.getPasswordHash() != null && (!account.isDeleted() || account.canBeRestored());
    }
}
