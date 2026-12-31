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
 * Remembers the last day on which a user opened VeryPlace, and counts how many users a day has. So we save no time, no page
 * and no older day of anybody.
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
            LocalDate day = LocalDate.parse(today);

            // The same user on a second device is still one user.
            if (accounts.saveLastActiveDay(accountId, day) == 1) {
                accounts.countActiveUser(day);
            }

            session.setAttribute(SAVED_DAY, today);
        }
    }
}
