package com.veryplace.admin.internal.controls;

import com.veryplace.common.UserInput;
import com.veryplace.controls.AnnouncementKind;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;

record ShowAnnouncementRequest(
        @NotNull AnnouncementKind kind,
        @NotEmpty @Size(max = 300) String text,

        @Schema(description = "Leave it out when the message stays until somebody removes it.") @Future
        Instant shownUntil) {

    ShowAnnouncementRequest {
        text = text == null ? null : UserInput.removeSpacesAround(text);
    }
}
