package com.veryplace.account.internal.photo;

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

/** Tells the owner that we took the photo away. */
@Component
@RequiredArgsConstructor
class PhotoEmails {

    private static final String PROFILE_PAGE = "/profile";

    private final AccountService accounts;
    private final EmailSender emailSender;
    private final FrontendProperties frontend;

    @Async
    @TransactionalEventListener
    void on(PhotoRemoved event) {
        accounts.findById(event.accountId()).map(this::photoRemoved).ifPresent(emailSender::send);
    }

    private EmailMessage photoRemoved(Account account) {
        return new EmailMessage(
                account.email(),
                "We removed your profile photo",
                List.of(
                        "We removed the photo of your VeryPlace account, because it is against our rules. Nobody sees it anymore.",
                        "Everything else in your account stays as it is. You can choose another photo on your profile page."),
                new EmailButton("Open your profile", frontend.addressOf(PROFILE_PAGE)));
    }
}
