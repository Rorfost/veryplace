package com.veryplace.files.internal.service;

import com.veryplace.common.BackgroundJob;
import com.veryplace.files.PictureUsers;
import com.veryplace.files.internal.persistence.FileRepository;
import java.time.Duration;
import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/** Deletes the pictures that no note has, so they do not use the space of anybody. */
@Slf4j
@Component
@RequiredArgsConstructor
class UnusedPictures {

    private static final String JOB = "delete-unused-pictures";

    /** Time to save the note after the picture. */
    private static final Duration NEW_FOR = Duration.ofDays(1);

    private static final int AT_ONCE = 1000;

    private static final UUID FIRST = new UUID(0, 0);

    private final FileRepository files;
    private final List<PictureUsers> users;

    /** For example, the user took the picture out of a note, and no old version of the note has it. */
    @BackgroundJob(JOB)
    public void deleteUnused() {
        Instant savedBefore = Instant.now().minus(NEW_FOR);
        List<UUID> next = files.findPartsAfter(FIRST, savedBefore, AT_ONCE);

        while (!next.isEmpty()) {
            deleteUnusedAmong(next);
            next = files.findPartsAfter(next.getLast(), savedBefore, AT_ONCE);
        }
    }

    private void deleteUnusedAmong(List<UUID> pictureIds) {
        Set<UUID> unused = new HashSet<>(pictureIds);
        users.forEach(user -> unused.removeAll(user.findUsed(pictureIds)));

        if (!unused.isEmpty()) {
            files.deleteParts(unused);
            log.info("Pictures that nothing uses any more: {}", unused.size());
        }
    }
}
