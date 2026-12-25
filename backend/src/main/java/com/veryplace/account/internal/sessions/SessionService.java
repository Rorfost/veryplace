package com.veryplace.account.internal.sessions;

import com.veryplace.account.internal.persistence.SecurityEventKind;
import com.veryplace.account.internal.shared.SecurityHistory;
import com.veryplace.common.LoginSessions;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The devices where the user is logged in. */
@Service
@RequiredArgsConstructor
class SessionService {

    private final LoginSessions sessions;
    private final SecurityHistory history;

    public List<SessionResponse> findAll(UUID accountId, HttpServletRequest request) {
        return sessions.findAll(accountId, request).stream()
                .map(SessionResponse::from)
                .toList();
    }

    @Transactional
    public void logOutDevice(UUID accountId, UUID sessionId) {
        if (!sessions.endOne(accountId, sessionId)) {
            throw new SessionNotFoundException();
        }

        history.record(accountId, SecurityEventKind.DEVICE_LOGGED_OUT);
    }

    @Transactional
    public void logOutOtherDevices(UUID accountId, HttpServletRequest request) {
        if (sessions.endOthers(accountId, request)) {
            history.record(accountId, SecurityEventKind.OTHER_DEVICES_LOGGED_OUT);
        }
    }
}
