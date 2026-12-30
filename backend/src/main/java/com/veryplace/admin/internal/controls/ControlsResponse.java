package com.veryplace.admin.internal.controls;

import com.veryplace.controls.Announcement;
import com.veryplace.controls.AppSwitch;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/** @param announcement empty when there is no message now */
record ControlsResponse(
        List<SwitchResponse> switches,
        @Schema(nullable = true) Announcement announcement) {

    record SwitchResponse(AppSwitch part, boolean isOn) {}
}
