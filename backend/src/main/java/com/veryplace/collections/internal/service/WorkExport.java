package com.veryplace.collections.internal.service;

import com.veryplace.access.Right;
import com.veryplace.collections.OpenCollection;
import com.veryplace.collections.internal.persistence.CollectionRepository;
import com.veryplace.collections.internal.persistence.WorkState;
import com.veryplace.export.ExportFiles;
import com.veryplace.export.ExportPart;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** What I have in collections, and who does what in mine. A secret list says only that it is one. */
@Component
@RequiredArgsConstructor
class WorkExport implements ExportPart {

    private final CollectionRepository collections;
    private final WorkService work;

    @Override
    public void write(UUID accountId, ExportFiles files) {
        files.addJsonList(
                "my-work",
                work.findMine(accountId).stream()
                        .map(mine -> new ExportedWork(
                                mine.collectionName(),
                                mine.thing().name(),
                                mine.work().note(),
                                mine.untilDay(),
                                mine.isDone())));
        files.addJsonList(
                "work-of-others",
                collections.findAllOf(accountId).stream()
                        .map(collection ->
                                new ExportedTeam(collection.getName(), findWorkers(accountId, collection.getId())))
                        .filter(team -> !team.work().isEmpty()));
    }

    /** With the same rules as the page, so a secret stays a secret here too. */
    private List<ExportedWorker> findWorkers(UUID ownerId, UUID collectionId) {
        OpenCollection mine = new OpenCollection(collectionId, ownerId, ownerId, Right.OWNER, null, true, false);

        return work.find(mine).places().stream()
                .flatMap(place -> place.workers().stream())
                .filter(worker -> worker.person() != null)
                .map(worker ->
                        new ExportedWorker(worker.person().name(), worker.work().state()))
                .toList();
    }

    private record ExportedWork(String collection, String name, String note, LocalDate until, boolean isDone) {}

    private record ExportedTeam(String collection, List<ExportedWorker> work) {}

    private record ExportedWorker(String person, WorkState state) {}
}
