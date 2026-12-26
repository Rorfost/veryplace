package com.veryplace.sharing.internal.secrets;

import com.veryplace.common.FrontendProperties;
import com.veryplace.sharing.AccessRules;
import com.veryplace.sharing.SharedItem;
import com.veryplace.sharing.SharedItemKind;
import com.veryplace.sharing.SharedItemPage;
import com.veryplace.sharing.SharingService;
import com.veryplace.sharing.errors.SharedItemExpiredException;
import com.veryplace.sharing.errors.SharedItemNotFoundException;
import com.veryplace.sharing.internal.persistence.SecretInfo;
import com.veryplace.sharing.internal.persistence.SharedItemRepository;
import com.veryplace.sharing.internal.persistence.SharedSecretEntity;
import com.veryplace.sharing.internal.persistence.SharedSecretRepository;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** Secrets that open only one time. The browser locks them, so we never have a secret that we can read. */
@Service
@RequiredArgsConstructor
public class SecretService {

    private static final Duration NORMAL_LIFETIME = Duration.ofDays(7);

    /** 30 days, and one hour more for a browser whose clock is a little ahead. */
    private static final Duration MAX_LIFETIME = Duration.ofDays(30).plusHours(1);

    /** After somebody opened it, or after its end. For this time, the owner can still look it up. */
    private static final Duration TIME_BEFORE_DELETION = Duration.ofDays(30);

    private static final int ONLY_ONE_OPEN = 1;

    private final SharingService sharing;
    private final SharedSecretRepository secrets;
    private final SharedItemRepository items;
    private final FrontendProperties frontend;

    @Transactional
    SecretResponse create(UUID accountId, CreateSecretRequest request) {
        AccessRules rules = new AccessRules(findEndDate(request.expiresAt()), request.password(), ONLY_ONE_OPEN);

        // An own name is easy to guess, so a secret has only its long code.
        SharedItem item = sharing.share(accountId, SharedItemKind.SECRET, null, rules);

        secrets.save(new SharedSecretEntity(item.id(), request.label(), request.encryptedText()));

        return toResponse(item, new SecretInfo(item.id(), request.label(), null));
    }

    /** Both queries see the same moment, so an item that the user deletes in between cannot break the list. */
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    SecretsResponse findPage(UUID accountId, UUID cursor) {
        SharedItemPage page = sharing.findPage(accountId, SharedItemKind.SECRET, cursor);

        List<UUID> ids = page.items().stream().map(SharedItem::id).toList();
        Map<UUID, SecretInfo> infos = secrets.findInfos(ids).stream()
                .collect(Collectors.toMap(SecretInfo::sharedItemId, Function.identity()));

        List<SecretResponse> items = page.items().stream()
                .map(item -> toResponse(item, infos.get(item.id())))
                .toList();

        return new SecretsResponse(items, page.nextCursor());
    }

    @Transactional(readOnly = true)
    SecretResponse find(UUID accountId, UUID secretId) {
        SharedItem item = sharing.find(accountId, secretId);

        return toResponse(item, findInfo(secretId));
    }

    /** The database deletes the content together with the shared item. */
    @Transactional
    void delete(UUID accountId, UUID secretId) {
        // Refuses the ID of another kind, such as a link. The sharing service checks the owner.
        findInfo(secretId);
        sharing.delete(accountId, secretId);
    }

    /**
     * Gives the locked secret away and deletes it. Only {@link SharingService#open} may run this, so the secret is gone
     * exactly when its one open counts.
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public String takeEncryptedText(UUID itemId) {
        return secrets.findById(itemId)
                .orElseThrow(SharedItemNotFoundException::new)
                .open()
                // The job below was faster.
                .orElseThrow(SharedItemExpiredException::new);
    }

    /** Runs in every copy of the backend. */
    @Scheduled(initialDelay = 1, fixedDelay = 60, timeUnit = TimeUnit.MINUTES)
    @Transactional
    public void emptyExpired() {
        secrets.emptyExpired(Instant.now());
    }

    /** Runs in every copy of the backend. The content is already gone, so this deletes only the label and the time. */
    @Scheduled(initialDelay = 1, fixedDelay = 60, timeUnit = TimeUnit.MINUTES)
    @Transactional
    public void deleteOld() {
        items.deleteSecretsThatEndedBefore(Instant.now().minus(TIME_BEFORE_DELETION));
    }

    private static Instant findEndDate(Instant chosen) {
        Instant now = Instant.now();

        if (chosen == null) {
            return now.plus(NORMAL_LIFETIME);
        }

        if (chosen.isAfter(now.plus(MAX_LIFETIME))) {
            throw new InvalidSecretEndDateException();
        }

        return chosen;
    }

    private SecretInfo findInfo(UUID secretId) {
        return secrets.findInfos(List.of(secretId)).stream().findFirst().orElseThrow(SharedItemNotFoundException::new);
    }

    private SecretResponse toResponse(SharedItem item, SecretInfo secret) {
        return SecretResponse.from(item, frontend.addressOf(item.path()), secret);
    }
}
