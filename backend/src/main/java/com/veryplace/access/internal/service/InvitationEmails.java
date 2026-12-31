package com.veryplace.access.internal.service;

import com.veryplace.access.AccessKind;
import com.veryplace.access.internal.persistence.AccessBlockRepository;
import com.veryplace.access.internal.persistence.AccessPeopleRepository;
import com.veryplace.access.internal.persistence.AccessPerson;
import com.veryplace.account.Account;
import com.veryplace.account.AccountService;
import com.veryplace.common.FrontendProperties;
import com.veryplace.email.EmailButton;
import com.veryplace.email.EmailMessage;
import com.veryplace.email.EmailSender;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Tells a person that somebody shares something. It has no word that the owner wrote, not even the name of the thing.
 * Otherwise people could send advertising with our emails.
 */
@Component
@RequiredArgsConstructor
class InvitationEmails {

    private static final String SHARED_WITH_ME_PAGE = "/shared";

    private final AccessPeopleRepository people;
    private final AccessBlockRepository blocks;
    private final AccountService accounts;
    private final InvitationLimits limits;
    private final EmailSender emailSender;
    private final FrontendProperties frontend;

    @Async
    @TransactionalEventListener
    void on(PersonInvited event) {
        people.findById(event.personId()).ifPresent(this::send);
    }

    private void send(AccessPerson person) {
        String address = person.email() == null ? emailOf(person.accountId()) : person.email();

        if (address == null || isBlocked(person)) {
            return;
        }

        boolean isWaiting = person.email() != null;
        limits.sendOnce(
                person.ownerId(),
                address,
                isWaiting,
                () -> emailSender.send(write(address, nameOf(person.ownerId()), person.kind(), isWaiting)));
    }

    private EmailMessage write(String address, String owner, AccessKind kind, boolean isWaiting) {
        String thing = switch (kind) {
            case COLLECTION -> "a collection";
            case NOTE -> "a note";
            case FILE -> "a file";
            default -> "something";
        };
        // The same words with and without an account. We never tell the owner, and the answer must not show it either.
        String note = isWaiting
                ? "Log in or sign up with this email address in the next 30 days to open it. After that, %s sees your name and your username."
                        .formatted(owner)
                : "You find it on the page \"Shared\".";

        return new EmailMessage(
                address,
                "%s shares %s with you".formatted(owner, thing),
                List.of(
                        "%s shares %s with you on VeryPlace.".formatted(owner, thing),
                        note,
                        "If you do not know this person, you can ignore this email, or block the person on the same page."),
                new EmailButton("Open it", frontend.addressOf(SHARED_WITH_ME_PAGE)));
    }

    /** The username and not the name, because a name can be any text. */
    private String nameOf(UUID ownerId) {
        return accounts.findUsername(ownerId).map(name -> "@" + name).orElse("Somebody");
    }

    private String emailOf(UUID accountId) {
        return accounts.findById(accountId).map(Account::email).orElse(null);
    }

    private boolean isBlocked(AccessPerson person) {
        Optional<UUID> accountId = person.email() == null
                ? Optional.of(person.accountId())
                : accounts.findIdByConfirmedEmail(person.email());

        return accountId.filter(id -> blocks.isBlocked(id, person.ownerId())).isPresent();
    }
}
