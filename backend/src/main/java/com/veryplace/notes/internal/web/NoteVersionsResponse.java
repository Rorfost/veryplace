package com.veryplace.notes.internal.web;

import com.veryplace.account.Person;
import com.veryplace.notes.internal.persistence.NoteVersion;
import com.veryplace.notes.internal.service.NoteVersionService;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The older texts of a note. The newest is first.
 *
 * @param daysKept after this time, an old version is gone
 */
record NoteVersionsResponse(List<OldVersion> items, long daysKept) {

    static NoteVersionsResponse from(List<NoteVersion> versions, Map<UUID, Person> people) {
        return new NoteVersionsResponse(
                versions.stream()
                        .map(version -> OldVersion.from(version, people))
                        .toList(),
                NoteVersionService.KEPT_FOR.toDays());
    }

    /**
     * @param text the start of the text, without a format
     * @param writtenAt the last change of this text
     * @param isMine false when somebody else wrote it last
     * @param writtenBy who else. Empty when this person has left VeryPlace
     */
    @Schema(name = "NoteVersion")
    record OldVersion(
            UUID id,
            @Schema(nullable = true) String title,
            String text,
            Instant writtenAt,
            boolean isMine,
            @Schema(nullable = true) Person writtenBy) {

        static OldVersion from(NoteVersion version, Map<UUID, Person> people) {
            UUID writer = version.writtenBy();

            return new OldVersion(
                    version.id(),
                    version.title(),
                    version.text(),
                    version.writtenAt(),
                    writer == null,
                    writer == null ? null : people.get(writer));
        }
    }
}
