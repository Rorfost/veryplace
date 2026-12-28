package com.veryplace.account.internal.shared;

import com.veryplace.account.errors.WrongCurrentPasswordException;
import com.veryplace.account.errors.WrongUsernameException;
import com.veryplace.account.internal.persistence.AccountEntity;
import com.veryplace.account.internal.persistence.UsernameRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * For people who only log in with Google, instead of {@link CurrentPasswords}. Everyone can see a username, so it only
 * stops mistakes and never replaces a password.
 */
@Component
@RequiredArgsConstructor
public class OwnUsernames {

    private final UsernameRepository usernames;

    /** @param username may be {@code null}, which is never right */
    public void check(AccountEntity account, String username) {
        if (account.getPasswordHash() != null) {
            throw new WrongCurrentPasswordException();
        }

        usernames
                .findCurrent(account.getId())
                .filter(current -> current.getUsername().equals(username))
                .orElseThrow(WrongUsernameException::new);
    }
}
