package com.veryplace.admin.internal.controls;

import com.veryplace.admin.internal.controls.ControlsResponse.SwitchResponse;
import com.veryplace.admin.internal.history.AdminAction;
import com.veryplace.admin.internal.history.AdminActionKind;
import com.veryplace.admin.internal.history.AdminHistory;
import com.veryplace.controls.Announcements;
import com.veryplace.controls.AppSwitch;
import com.veryplace.controls.AppSwitches;
import java.util.UUID;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
class ControlService {

    private final AppSwitches switches;
    private final Announcements announcements;
    private final AdminHistory history;

    @Transactional(readOnly = true)
    public ControlsResponse find() {
        return new ControlsResponse(
                Stream.of(AppSwitch.values())
                        .map(part -> new SwitchResponse(part, switches.isOn(part)))
                        .toList(),
                announcements.findCurrent().orElse(null));
    }

    @Transactional
    public ControlsResponse change(UUID adminId, AppSwitch part, boolean isOn) {
        if (switches.isOn(part) != isOn) {
            switches.change(part, isOn);
            history.record(AdminAction.aboutApp(
                    adminId, isOn ? AdminActionKind.SWITCHED_ON : AdminActionKind.SWITCHED_OFF, part.title()));
        }

        return find();
    }

    @Transactional
    public ControlsResponse announce(UUID adminId, ShowAnnouncementRequest request) {
        announcements.show(request.kind(), request.text(), request.shownUntil());
        history.record(AdminAction.aboutApp(adminId, AdminActionKind.ANNOUNCEMENT_SHOWN, request.text()));

        return find();
    }

    @Transactional
    public ControlsResponse removeAnnouncement(UUID adminId) {
        if (announcements.findCurrent().isPresent()) {
            announcements.remove();
            history.record(AdminAction.aboutApp(adminId, AdminActionKind.ANNOUNCEMENT_REMOVED, null));
        }

        return find();
    }
}
