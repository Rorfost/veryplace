package com.veryplace.trash.internal.web;

import com.veryplace.common.ApiErrors;
import com.veryplace.common.TooManyRequestsException;
import com.veryplace.trash.TrashKind;
import com.veryplace.trash.TrashPosition;
import com.veryplace.trash.internal.service.TrashService;
import com.veryplace.trash.internal.service.TrashedItemNotFoundException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/trash")
@RequiredArgsConstructor
class TrashController {

    private final TrashService trash;

    @Operation(
            summary = "Show my trash",
            description =
                    "Deleted notes, tasks, bookmarks and files of the last 30 days. The last deleted one is first. To"
                            + " restore an item, use the address of its kind, such as \"/notes/{noteId}/restore\".")
    @GetMapping
    TrashResponse showMyTrash(
            @AuthenticationPrincipal UUID accountId,
            @Parameter(
                            description = "The \"nextCursor\" of the page before. Leave it out for the first page.",
                            schema = @Schema(type = "string"))
                    @RequestParam(required = false)
                    TrashPosition cursor) {
        return TrashResponse.from(trash.findPage(accountId, cursor));
    }

    @Operation(
            summary = "Delete an item forever",
            description = "Only for an item in the trash. Nobody can bring it back, also not our team.")
    @ApiErrors({TrashedItemNotFoundException.class, TooManyRequestsException.class})
    @DeleteMapping("/{kind}/{itemId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void deleteForever(
            @AuthenticationPrincipal UUID accountId, @PathVariable TrashKind kind, @PathVariable UUID itemId) {
        trash.deleteForever(accountId, kind, itemId);
    }

    @Operation(
            summary = "Empty my trash",
            description = "Deletes everything in the trash forever. Nobody can bring it back, also not our team.")
    @ApiErrors(TooManyRequestsException.class)
    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void emptyTrash(@AuthenticationPrincipal UUID accountId) {
        trash.empty(accountId);
    }
}
