package com.veryplace.account.internal.emailchange;

import com.veryplace.account.internal.persistence.AccountEntity;
import com.veryplace.account.internal.persistence.AccountRepository;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Helps an email address to move to an account. Use it only for someone who opened a link in its inbox. */
@Component
@RequiredArgsConstructor
class EmailAddresses {

    private final AccountRepository accounts;

    /**
     * Deletes a sign-up with this address that nobody has confirmed. A stranger may have made it, and nobody can log in
     * to such an account, so it holds no data.
     *
     * @return false when the address belongs to a real account. This includes a deleted one that can still come back
     */
    boolean makeFree(String email) {
        Optional<AccountEntity> existing = accounts.findAndLockByEmail(email);

        if (existing.isEmpty()) {
            return true;
        }

        if (!existing.get().isWaitingForVerification()) {
            return false;
        }

        accounts.delete(existing.get());
        // Delete it now. Hibernate would do it last, after it has given the address to the other account.
        accounts.flush();

        return true;
    }
}
