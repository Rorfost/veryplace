package com.veryplace.account.internal.username;

import com.veryplace.account.internal.persistence.AccountRepository;
import com.veryplace.common.SupportProperties;
import com.veryplace.common.TeamProperties;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** The accounts of VeryPlace itself. Private settings hold their addresses, so nobody can become one inside the app. */
@Component
@RequiredArgsConstructor
class OurAccounts {

    private final AccountRepository accounts;
    private final TeamProperties team;
    private final SupportProperties support;

    /** The email must be confirmed, because everybody can type our address at the sign-up. */
    boolean contains(UUID accountId) {
        return accounts.hasConfirmedEmail(accountId, team.email())
                || accounts.hasConfirmedEmail(accountId, support.email());
    }
}
