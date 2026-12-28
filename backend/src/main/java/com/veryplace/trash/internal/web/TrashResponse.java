package com.veryplace.trash.internal.web;

import com.veryplace.trash.internal.service.TrashPage;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/** @param nextCursor send it back to get the next page. Empty on the last page */
record TrashResponse(
        List<TrashedItemResponse> items,
        @Schema(nullable = true) String nextCursor) {

    static TrashResponse from(TrashPage page) {
        return new TrashResponse(
                page.items().stream().map(TrashedItemResponse::from).toList(),
                page.next() == null ? null : page.next().toString());
    }
}
