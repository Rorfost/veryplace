package com.veryplace.account.internal.shared;

import com.veryplace.account.internal.persistence.EmailChangeRepository;
import com.veryplace.account.internal.persistence.PasswordResetRepository;
import com.veryplace.common.LoginSessions;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** Everything that gets somebody into an account without a new login. */
@Component
@RequiredArgsConstructor
public class OpenAccess {

    private final PasswordResetRepository resets;
    private final EmailChangeRepository emailChanges;
    private final LoginSessions sessions;

    /**
     * Logs the user out everywhere, and stops the links in emails that we sent before. The link to undo an email change
     * stays, because it is only for the real owner.
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public void close(UUID accountId) {
        resets.deleteById(accountId);
        emailChanges.deleteById(accountId);
        sessions.endAll(accountId);
    }
}
