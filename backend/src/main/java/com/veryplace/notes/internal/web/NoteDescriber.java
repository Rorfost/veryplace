package com.veryplace.notes.internal.web;

import com.veryplace.access.AccessService;
import com.veryplace.access.MyAccess;
import com.veryplace.account.AccountService;
import com.veryplace.account.Person;
import com.veryplace.notes.internal.persistence.NoteEntity;
import com.veryplace.notes.internal.service.NoteShareService;
import com.veryplace.sharing.ShareLink;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Makes the answer about one note for the person who asks. */
@Component
@RequiredArgsConstructor
class NoteDescriber {

    private final NoteShareService shares;
    private final AccessService access;
    private final AccountService accounts;

    NoteResponse describe(UUID accountId, NoteEntity note) {
        MyAccess mine = access.describe(accountId, note);
        ShareLink share =
                mine.isToAnOwnThing() ? shares.findLink(accountId, note.getId()).orElse(null) : null;

        UUID writerId = note.getWriterId();
        boolean isWrittenByMe = accountId.equals(writerId);
        Person writer =
                isWrittenByMe ? null : accounts.findPeople(List.of(writerId)).get(writerId);

        return NoteResponse.from(note, mine, share, isWrittenByMe, writer);
    }
}
