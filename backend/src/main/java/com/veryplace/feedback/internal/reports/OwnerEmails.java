package com.veryplace.feedback.internal.reports;

import com.veryplace.account.AccountService;
import com.veryplace.common.FrontendProperties;
import com.veryplace.email.EmailButton;
import com.veryplace.email.EmailMessage;
import com.veryplace.email.EmailSender;
import com.veryplace.feedback.internal.persistence.ReportCaseEntity;
import com.veryplace.feedback.internal.persistence.ReportCaseRepository;
import com.veryplace.feedback.internal.persistence.ReportDecisionEntity;
import com.veryplace.feedback.internal.persistence.ReportDecisionRepository;
import com.veryplace.sharing.BlockReason;
import com.veryplace.sharing.ReportedItem;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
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
    private final CaseItems items;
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
        ReportCaseEntity reportCase = cases.findById(decision.getCaseId()).orElse(null);
        ReportedItem item = Optional.ofNullable(reportCase).flatMap(items::find).orElse(null);

        // Without an account, nobody left us an address.
        if (item == null || item.ownerId() == null) {
            return;
        }

        String thing = reportCase.isAboutThing() ? nameOf(item, items.findName(reportCase)) : null;

        accounts.findById(item.ownerId()).ifPresent(owner -> {
            switch (decision.getDecision()) {
                case TURNED_OFF ->
                    emailSender.send(
                            thing == null
                                    ? turnedOff(owner.email(), item, decision.getBlockReason())
                                    : stoppedForOthers(owner.email(), item, thing, decision.getBlockReason()));
                case TURNED_ON ->
                    emailSender.send(
                            thing == null ? turnedOn(owner.email(), item) : openForOthers(owner.email(), item, thing));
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

    /** The thing may never have had a link, so its name says which one it is. */
    private EmailMessage stoppedForOthers(String email, ReportedItem item, String thing, BlockReason reason) {
        return new EmailMessage(
                email,
                "We stopped the sharing of your " + nameOf(item),
                List.of(
                        "Nobody else can open %s anymore, because %s. This is against our rules, so it stays like this."
                                .formatted(thing, describe(reason)),
                        "Somebody who has access reported it, and a person from our team decided. We did not look at the content. You still have it in your account, but you cannot share it.",
                        "Do you think this is a mistake? Log in, choose \"Send feedback\" in the menu, and tell us why. Then we look at it again. You can also go to a court."),
                openVeryPlace());
    }

    private EmailMessage openForOthers(String email, ReportedItem item, String thing) {
        return new EmailMessage(
                email,
                "You can share your %s again".formatted(nameOf(item)),
                List.of(
                        "We looked at the report about %s again and changed our decision. The people in its list can open it again."
                                .formatted(thing),
                        "We are sorry for the trouble."),
                openVeryPlace());
    }

    /** Such as: your note "Hotels". */
    private static String nameOf(ReportedItem item, Optional<String> name) {
        return name.filter(found -> !found.isEmpty())
                .map(found -> "your %s \"%s\"".formatted(nameOf(item), found))
                .orElse("your " + nameOf(item));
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
