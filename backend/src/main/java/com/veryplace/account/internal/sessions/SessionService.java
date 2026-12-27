package com.veryplace.account.internal.sessions;

import com.veryplace.account.SecurityEventKind;
import com.veryplace.account.errors.UserChangedException;
import com.veryplace.account.errors.UserNotFoundException;
import com.veryplace.account.internal.persistence.AccountRepository;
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
public class SessionService {

    private final AccountRepository accounts;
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

    /** The admin logs the user out on one device. */
    @Transactional
    public void logOutDeviceByUs(UUID accountId, UUID sessionId) {
        checkThatAccountExists(accountId);

        if (!sessions.endOne(accountId, sessionId)) {
            throw new UserChangedException();
        }

        history.recordOurChange(accountId, SecurityEventKind.DEVICE_LOGGED_OUT_BY_US);
    }

    /** The admin logs the user out on all devices. */
    @Transactional
    public void logOutEverywhereByUs(UUID accountId) {
        checkThatAccountExists(accountId);

        sessions.endAll(accountId);
        history.recordOurChange(accountId, SecurityEventKind.ALL_DEVICES_LOGGED_OUT_BY_US);
    }

    private void checkThatAccountExists(UUID accountId) {
        if (!accounts.existsById(accountId)) {
            throw new UserNotFoundException();
        }
    }
}
