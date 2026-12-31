package com.veryplace.account.internal.settings;

import com.veryplace.account.TimeZoneChanged;
import com.veryplace.account.internal.persistence.AccountEntity;
import com.veryplace.account.internal.persistence.AccountRepository;
import com.veryplace.account.internal.persistence.AccountSettingsEntity;
import com.veryplace.account.internal.persistence.AccountSettingsRepository;
import com.veryplace.account.internal.shared.AccountDeletedException;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Reads and changes what a user chose in the settings. */
@Service
@RequiredArgsConstructor
public class SettingsService {

    private final AccountRepository accounts;
    private final AccountSettingsRepository settings;
    private final ApplicationEventPublisher events;

    @Transactional(readOnly = true)
    public boolean hasDeveloperMode(UUID accountId) {
        return settings.findById(accountId)
                .filter(AccountSettingsEntity::isDeveloperMode)
                .isPresent();
    }

    @Transactional(readOnly = true)
    public SettingsResponse show(UUID accountId) {
        accounts.findUsableById(accountId).orElseThrow(AccountDeletedException::new);

        return toResponse(settings.findById(accountId).orElseGet(() -> new AccountSettingsEntity(accountId)));
    }

    /** Changes only the settings that the request has. */
    @Transactional
    public SettingsResponse change(UUID accountId, UpdateSettingsRequest request) {
        // Two tabs of one user must wait for each other. Otherwise both could create the row.
        accounts.findAndLockById(accountId).filter(AccountEntity::isUsable).orElseThrow(AccountDeletedException::new);

        AccountSettingsEntity saved =
                settings.findById(accountId).orElseGet(() -> settings.save(new AccountSettingsEntity(accountId)));

        if (request.theme() != null) {
            saved.chooseTheme(request.theme());
        }

        if (request.timeZone() != null && !request.timeZone().equals(saved.getTimeZone())) {
            saved.chooseTimeZone(request.timeZone());
            events.publishEvent(new TimeZoneChanged(accountId, request.timeZone()));
        }

        if (request.developerMode() != null) {
            saved.changeDeveloperMode(request.developerMode());
        }

        return toResponse(saved);
    }

    private static SettingsResponse toResponse(AccountSettingsEntity settings) {
        return new SettingsResponse(settings.getTheme(), settings.getTimeZone(), settings.isDeveloperMode());
    }
}
