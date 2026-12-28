package com.veryplace.account.internal.username;

import com.veryplace.account.Account;
import com.veryplace.account.AccountService;
import com.veryplace.common.FrontendProperties;
import com.veryplace.email.EmailButton;
import com.veryplace.email.EmailMessage;
import com.veryplace.email.EmailSender;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

/** Tells the owner that the account needs another username. */
@Component
@RequiredArgsConstructor
class UsernameEmails {

    private static final String LOGIN_PAGE = "/login";

    private final AccountService accounts;
    private final EmailSender emailSender;
    private final FrontendProperties frontend;

    @Async
    @TransactionalEventListener
    void on(UsernameRemoved event) {
        // The user can be faster than this email and have a new one already.
        accounts.findById(event.accountId())
                .filter(account -> accounts.findUsername(account.id()).isEmpty())
                .map(this::newUsernameNeeded)
                .ifPresent(emailSender::send);
    }

    private EmailMessage newUsernameNeeded(Account account) {
        return new EmailMessage(
                account.email(),
                "Choose a new username",
                List.of(
                        "We removed the username of your VeryPlace account, because it is against our rules.",
                        "Links with this username do not work anymore. Log in and choose another one. Then your links work with the new name."),
                new EmailButton("Log in", frontend.addressOf(LOGIN_PAGE)));
    }
}
