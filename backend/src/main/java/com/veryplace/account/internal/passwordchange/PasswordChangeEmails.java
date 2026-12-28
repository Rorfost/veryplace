package com.veryplace.account.internal.passwordchange;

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

/** Tells the owner that someone changed the password in the settings. */
@Component
@RequiredArgsConstructor
class PasswordChangeEmails {

    private static final String FORGOT_PASSWORD_PAGE = "/forgot-password";

    private final AccountService accounts;
    private final EmailSender emailSender;
    private final FrontendProperties frontend;

    @Async
    @TransactionalEventListener
    void on(PasswordChangedInSettings event) {
        accounts.findById(event.accountId()).map(this::passwordChanged).ifPresent(emailSender::send);
    }

    private EmailMessage passwordChanged(Account account) {
        return new EmailMessage(
                account.email(),
                "Your password was changed",
                List.of(
                        "The password of your VeryPlace account was changed in the settings. You are still logged in on that device, and logged out on all others. If it was you, you can ignore this email.",
                        "If it was not you, someone else knew your password. Choose a new one now. This also logs that person out."),
                new EmailButton("Choose a new password", frontend.addressOf(FORGOT_PASSWORD_PAGE)));
    }
}
