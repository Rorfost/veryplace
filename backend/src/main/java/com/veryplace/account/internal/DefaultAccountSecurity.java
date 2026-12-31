package com.veryplace.account.internal;

import com.veryplace.account.AccountSecurity;
import com.veryplace.account.SecurityEventKind;
import com.veryplace.account.errors.NoPasswordException;
import com.veryplace.account.errors.WrongCurrentPasswordException;
import com.veryplace.account.internal.shared.CurrentPasswords;
import com.veryplace.account.internal.shared.SecurityHistory;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
class DefaultAccountSecurity implements AccountSecurity {

    private final CurrentPasswords currentPasswords;
    private final SecurityHistory history;

    @Override
    public boolean isCurrentPassword(UUID accountId, String password) {
        try {
            currentPasswords.check(accountId, password);

            return true;
        } catch (WrongCurrentPasswordException | NoPasswordException exception) {
            return false;
        }
    }

    @Override
    public void recordAdminAreaOpened(UUID accountId) {
        history.record(accountId, SecurityEventKind.ADMIN_AREA_OPENED);
    }

    @Override
    public void recordAccessChange(UUID accountId, AccessChange change) {
        history.record(
                accountId,
                switch (change) {
                    case GIVEN -> SecurityEventKind.ACCESS_GIVEN;
                    case CHANGED -> SecurityEventKind.ACCESS_CHANGED;
                    case TAKEN_AWAY -> SecurityEventKind.ACCESS_TAKEN_AWAY;
                });
    }
}
