package com.veryplace.trash.internal.web;

import com.veryplace.trash.TrashKind;
import com.veryplace.trash.TrashTime;
import com.veryplace.trash.TrashedItem;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.UUID;

/**
 * One deleted item. To read it, its owner restores it first.
 *
 * @param name the title, or the first words of a note, the address of a bookmark, or the name of a file. Empty for an
 *     empty note
 * @param restoreUntil after this time, the item is gone for good
 */
record TrashedItemResponse(
        UUID id, TrashKind kind, @Schema(nullable = true) String name, Instant deletedAt, Instant restoreUntil) {

    static TrashedItemResponse from(TrashedItem item) {
        return new TrashedItemResponse(
                item.id(), item.kind(), item.name(), item.deletedAt(), TrashTime.endFor(item.deletedAt()));
    }
}
