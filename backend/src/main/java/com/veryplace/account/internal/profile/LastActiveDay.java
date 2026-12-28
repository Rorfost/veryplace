package com.veryplace.account.internal.profile;

import com.veryplace.account.internal.persistence.AccountRepository;
import jakarta.servlet.http.HttpSession;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Remembers the last day on which a user opened VeryPlace. We need it to count how many new users come back. So we save
 * no time, no page and no older day.
 */
@Service
@RequiredArgsConstructor
class LastActiveDay {

    private static final String SAVED_DAY = "last-active-day";

    private final AccountRepository accounts;

    /** Every page asks for the account, so the session remembers the day and only the first page of a day saves it. */
    @Transactional
    void remember(UUID accountId, HttpSession session) {
        String today = LocalDate.now(ZoneOffset.UTC).toString();

        if (!today.equals(session.getAttribute(SAVED_DAY))) {
            accounts.saveLastActiveDay(accountId, LocalDate.parse(today));
            session.setAttribute(SAVED_DAY, today);
        }
    }
}
