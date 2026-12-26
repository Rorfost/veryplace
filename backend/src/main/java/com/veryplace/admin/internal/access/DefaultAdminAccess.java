package com.veryplace.admin.internal.access;

import com.veryplace.account.AccountService;
import com.veryplace.common.AdminAccess;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import java.time.Instant;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@EnableConfigurationProperties(AdminProperties.class)
class DefaultAdminAccess implements AdminAccess {

    private final AdminProperties settings;
    private final AccountService accounts;

    DefaultAdminAccess(AdminProperties settings, AccountService accounts) {
        this.settings = settings;
        this.accounts = accounts;

        if (settings.isHalfSet()) {
            log.warn("The admin area is off, because it needs both ADMIN_EMAIL and ADMIN_CODE_KEY");
        }
    }

    /** Asks the database each time, so a deleted account or a new email address counts at once. */
    @Override
    public boolean isAdmin(UUID accountId) {
        return settings.isOn() && accounts.hasConfirmedEmail(accountId, settings.email());
    }

    @Override
    public boolean isUnlocked(HttpServletRequest request) {
        HttpSession login = request.getSession(false);

        return login != null && AdminLock.use(login, Instant.now());
    }
}
