package com.veryplace.account.internal.export;

import com.veryplace.account.AccountExport;
import com.veryplace.account.ConfirmOwnerRequest;
import com.veryplace.account.ExportedAccount;
import com.veryplace.account.SecurityEventKind;
import com.veryplace.account.SecurityEventsResponse;
import com.veryplace.account.internal.persistence.AccountEntity;
import com.veryplace.account.internal.persistence.AccountRepository;
import com.veryplace.account.internal.persistence.AccountSettingsEntity;
import com.veryplace.account.internal.persistence.AccountSettingsRepository;
import com.veryplace.account.internal.persistence.UsernameEntity;
import com.veryplace.account.internal.persistence.UsernameRepository;
import com.veryplace.account.internal.photo.PhotoService;
import com.veryplace.account.internal.securityhistory.SecurityHistoryService;
import com.veryplace.account.internal.shared.AccountDeletedException;
import com.veryplace.account.internal.shared.CurrentPasswords;
import com.veryplace.account.internal.shared.OwnUsernames;
import com.veryplace.account.internal.shared.SecurityHistory;
import java.io.InputStream;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
class DefaultAccountExport implements AccountExport {

    private final AccountRepository accounts;
    private final UsernameRepository usernames;
    private final AccountSettingsRepository settings;
    private final CurrentPasswords currentPasswords;
    private final OwnUsernames ownUsernames;
    private final SecurityHistory history;
    private final SecurityHistoryService securityEvents;
    private final PhotoService photos;

    @Override
    public void confirmOwner(UUID accountId, ConfirmOwnerRequest request) {
        if (request.currentPassword() == null) {
            ownUsernames.check(findAccount(accountId), request.username());
        } else {
            currentPasswords.check(accountId, request.currentPassword());
        }
    }

    @Override
    @Transactional
    public void recordExport(UUID accountId) {
        history.record(accountId, SecurityEventKind.DATA_DOWNLOADED);
    }

    @Override
    @Transactional(readOnly = true)
    public ExportedAccount find(UUID accountId) {
        AccountEntity account = findAccount(accountId);
        Optional<AccountSettingsEntity> chosen = settings.findById(accountId);

        List<String> oldUsernames = usernames.findOld(accountId).stream()
                .map(UsernameEntity::getUsername)
                .toList();

        return new ExportedAccount(
                account.getName(),
                account.getEmail(),
                account.getCreatedAt(),
                usernames
                        .findCurrent(accountId)
                        .map(UsernameEntity::getUsername)
                        .orElse(null),
                oldUsernames,
                account.getPasswordHash() != null,
                account.getGoogleId() != null,
                chosen.map(AccountSettingsEntity::getTheme).map(Enum::name).orElse(null),
                chosen.map(AccountSettingsEntity::getTimeZone).orElse(null),
                account.getLastActiveOn());
    }

    @Override
    public SecurityEventsResponse findSecurityEvents(UUID accountId, UUID cursor) {
        return securityEvents.findPage(accountId, cursor);
    }

    @Override
    public boolean hasPhoto(UUID accountId) {
        return findAccount(accountId).getPhotoId() != null;
    }

    @Override
    public InputStream openPhoto(UUID accountId) {
        return photos.open(accountId, findAccount(accountId).getPhotoId());
    }

    private AccountEntity findAccount(UUID accountId) {
        return accounts.findUsableById(accountId).orElseThrow(AccountDeletedException::new);
    }
}
