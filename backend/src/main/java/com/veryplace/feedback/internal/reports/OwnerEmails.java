package com.veryplace.feedback.internal.reports;

import com.veryplace.account.AccountService;
import com.veryplace.common.FrontendProperties;
import com.veryplace.email.EmailButton;
import com.veryplace.email.EmailMessage;
import com.veryplace.email.EmailSender;
import com.veryplace.feedback.internal.persistence.ReportCaseRepository;
import com.veryplace.feedback.internal.persistence.ReportDecisionEntity;
import com.veryplace.feedback.internal.persistence.ReportDecisionRepository;
import com.veryplace.sharing.BlockReason;
import com.veryplace.sharing.ReportedItem;
import com.veryplace.sharing.ReportedItems;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

/** Tells the owner of an item that the admin turned it off, and why. Never say who reported it. */
@Component
@RequiredArgsConstructor
class OwnerEmails {

    private static final String LOGIN_PAGE = "/login";

    private final ReportDecisionRepository decisions;
    private final ReportCaseRepository cases;
    private final ReportedItems items;
    private final AccountService accounts;
    private final EmailSender emailSender;
    private final FrontendProperties frontend;

    @Async
    @TransactionalEventListener
    void on(CaseDecided event) {
        // After a problem with the emails, this can run hours later. The admin may have decided again by then.
        decisions.findById(event.decisionId()).filter(this::isTheNewest).ifPresent(this::tellOwner);
    }

    private boolean isTheNewest(ReportDecisionEntity decision) {
        UUID newest = decisions
                .findAllByCaseIdOrderByIdDesc(decision.getCaseId())
                .getFirst()
                .getId();

        return decision.getId().equals(newest);
    }

    private void tellOwner(ReportDecisionEntity decision) {
        ReportedItem item = cases.findById(decision.getCaseId())
                .flatMap(reportCase -> items.find(reportCase.getSharedItemId()))
                .orElse(null);

        // Without an account, nobody left us an address.
        if (item == null || item.ownerId() == null) {
            return;
        }

        accounts.findById(item.ownerId()).ifPresent(owner -> {
            switch (decision.getDecision()) {
                case TURNED_OFF -> emailSender.send(turnedOff(owner.email(), item, decision.getBlockReason()));
                case TURNED_ON -> emailSender.send(turnedOn(owner.email(), item));
                case NOTHING_WRONG, ITEM_GONE -> {}
            }
        });
    }

    private EmailMessage turnedOff(String email, ReportedItem item, BlockReason reason) {
        return new EmailMessage(
                email,
                "We turned off your " + nameOf(item),
                List.of(
                        "Nobody can open %s anymore, because %s. This is against our rules, so it stays off."
                                .formatted(frontend.addressOf(item.path()), describe(reason)),
                        "Somebody reported it, and a person from our team looked at it and decided. You still see it in your account, but you cannot change or delete it.",
                        "Do you think this is a mistake? Log in, choose \"Send feedback\" in the menu, and tell us why. Then we look at it again. You can also go to a court."),
                openVeryPlace());
    }

    private EmailMessage turnedOn(String email, ReportedItem item) {
        return new EmailMessage(
                email,
                "Your %s is on again".formatted(nameOf(item)),
                List.of(
                        "We looked at %s again and changed our decision. We do not stop it anymore, and you can change and delete it again."
                                .formatted(frontend.addressOf(item.path())),
                        "We are sorry for the trouble."),
                openVeryPlace());
    }

    private static String nameOf(ReportedItem item) {
        return item.kind().name().toLowerCase(Locale.ROOT);
    }

    /** The owner reads the same reason on the page of the item. */
    private static String describe(BlockReason reason) {
        return switch (reason) {
            case SPAM -> "it looks like spam";
            case PHISHING -> "it may try to steal data from people";
            case HARMFUL -> "it may be harmful";
            // The admin cannot choose this one.
            case DANGEROUS_WEBSITE -> "its website may be dangerous";
        };
    }

    private EmailButton openVeryPlace() {
        return new EmailButton("Open VeryPlace", frontend.addressOf(LOGIN_PAGE));
    }
}
