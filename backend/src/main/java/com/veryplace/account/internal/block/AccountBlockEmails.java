package com.veryplace.account.internal.block;

import com.veryplace.account.internal.persistence.AccountEntity;
import com.veryplace.account.internal.persistence.AccountRepository;
import com.veryplace.common.FrontendProperties;
import com.veryplace.email.EmailButton;
import com.veryplace.email.EmailMessage;
import com.veryplace.email.EmailSender;
import java.util.List;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Tells the owner when we block an account, and when it works again.
 *
 * <p>After a problem with the emails, this can run hours later. So it looks again if the email is still true.
 */
@Component
@RequiredArgsConstructor
class AccountBlockEmails {

    private static final String LOGIN_PAGE = "/login";

    private final AccountRepository accounts;
    private final BlockExplanation explanation;
    private final EmailSender emailSender;
    private final FrontendProperties frontend;

    @Async
    @TransactionalEventListener
    void on(AccountBlocked event) {
        accounts.findById(event.accountId())
                .filter(AccountEntity::isBlocked)
                .map(this::blocked)
                .ifPresent(emailSender::send);
    }

    @Async
    @TransactionalEventListener
    void on(AccountUnblocked event) {
        accounts.findUsableById(event.accountId()).map(this::unblocked).ifPresent(emailSender::send);
    }

    private EmailMessage blocked(AccountEntity account) {
        Stream<String> whatHappened = Stream.of(
                "Nobody can log in to it now, and nobody can open what you shared. We did not delete anything.",
                "You can also go to a court.");

        return new EmailMessage(
                account.getEmail(),
                "Your account is blocked",
                Stream.concat(explanation.forReason(account.getBlockReason()).stream(), whatHappened)
                        .toList(),
                null);
    }

    private EmailMessage unblocked(AccountEntity account) {
        return new EmailMessage(
                account.getEmail(),
                "Your account works again",
                List.of(
                        "We looked at your VeryPlace account again and changed our decision. You can log in, and people can open what you shared.",
                        "We are sorry for the trouble."),
                new EmailButton("Log in", frontend.addressOf(LOGIN_PAGE)));
    }
}
