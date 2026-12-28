package com.veryplace.account.internal.google;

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

/** Tells the owner that Google can now open the account. */
@Component
@RequiredArgsConstructor
class GoogleLoginEmails {

    private static final String LOGIN_PAGE = "/login";

    private final AccountService accounts;
    private final EmailSender emailSender;
    private final FrontendProperties frontend;

    @Async
    @TransactionalEventListener
    void on(GoogleLoginAdded event) {
        accounts.findById(event.accountId()).map(this::googleLoginAdded).ifPresent(emailSender::send);
    }

    private EmailMessage googleLoginAdded(Account account) {
        return new EmailMessage(
                account.email(),
                "Google login was added",
                List.of(
                        "Someone logged in to your VeryPlace account with the Google account of this email address. If it was you, you can now log in with Google or with your password.",
                        "If it was not you, someone else may be able to use your Google account. Change the password of your Google account first."),
                new EmailButton("Log in", frontend.addressOf(LOGIN_PAGE)));
    }
}
