package com.veryplace.community.internal.service;

import com.veryplace.account.AccountService;
import com.veryplace.community.internal.persistence.PeopleFollowerRepository;
import com.veryplace.community.internal.persistence.ReactionRepository;
import com.veryplace.export.ExportFiles;
import com.veryplace.export.ExportPart;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Whom this user follows, and the own thanks and saves. Who follows this user is the data of other people. */
@Component
@RequiredArgsConstructor
class CommunityExport implements ExportPart {

    private final PeopleFollowerRepository followers;
    private final ReactionRepository reactions;
    private final AccountService accounts;

    @Override
    public void write(UUID accountId, ExportFiles files) {
        files.addJsonList(
                "followed-people",
                accounts.findPeople(followers.findFollowedIds(accountId)).values().stream()
                        .map(person -> new ExportedPerson(person.name(), person.username())));
        files.addJsonList(
                "thanked-collections",
                reactions.findThankedBy(accountId).stream().map(ExportedReaction::new));
        files.addJsonList(
                "counted-saves", reactions.findSavedBy(accountId).stream().map(ExportedReaction::new));
    }

    private record ExportedPerson(String name, String username) {}

    /** A collection of somebody else. Only its ID, because its owner can close it at any time. */
    private record ExportedReaction(UUID collectionId) {}
}
