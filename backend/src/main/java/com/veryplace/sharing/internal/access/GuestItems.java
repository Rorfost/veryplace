package com.veryplace.sharing.internal.access;

import com.veryplace.account.AccountService;
import com.veryplace.common.Sha256;
import com.veryplace.sharing.SharedItemKind;
import com.veryplace.sharing.errors.SharedItemLockedException;
import com.veryplace.sharing.errors.SharedItemNotFoundException;
import com.veryplace.sharing.internal.persistence.SharedItemEntity;
import com.veryplace.sharing.internal.persistence.SharedItemRepository;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.crypto.keygen.Base64StringKeyGenerator;
import org.springframework.security.crypto.keygen.StringKeyGenerator;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * What guests share, so people without an account. They get only the basics: a link or a text that works for 30 days.
 *
 * <p>The browser of the guest gets a secret key for each item. Whoever has the key can delete the item, or move it into
 * an account.
 */
@Component
@RequiredArgsConstructor
public class GuestItems {

    private static final Duration LIFETIME = Duration.ofDays(30);

    /** After the end, nobody else gets the name for this time. A stranger could send people from old links anywhere. */
    private static final Duration TIME_BEFORE_DELETION = Duration.ofDays(30);

    private static final int KEY_BYTES = 32;
    private static final StringKeyGenerator KEYS =
            new Base64StringKeyGenerator(Base64.getUrlEncoder().withoutPadding(), KEY_BYTES);

    /** The rule in the database that every name of a guest exists only once. */
    private static final String UNIQUE_NAME = "shared_items_guest_name_unique";

    private final SharedItemRepository items;
    private final ShareCodes codes;
    private final AccountService accounts;
    private final SharingLimits limits;

    /**
     * Stops a network that shares too much. Call it before every {@link #share}, and before a transaction starts.
     *
     * @param network see {@link com.veryplace.common.ClientAddress}
     */
    public void checkLimits(String network) {
        limits.checkGuest(network);
    }

    /**
     * Call it in the transaction that saves the content.
     *
     * @param name the end of the link, such as "my-trip". {@code null} gives a link with only a code
     */
    @Transactional
    public GuestItem share(SharedItemKind kind, String name) {
        if (name != null && !isFree(name)) {
            throw new GuestNameTakenException();
        }

        String key = KEYS.generateKey();
        SharedItemEntity item = save(SharedItemEntity.ofGuest(
                kind,
                codes.findFree(kind),
                name,
                Sha256.hash(key),
                Instant.now().plus(LIFETIME)));

        return new GuestItem(item.getId(), key, item.getPublicPath(), item.getExpiresAt());
    }

    /** Deletes the item for good. Then the name is free at once, because the guest may have made a typing mistake. */
    @Transactional
    public void delete(UUID itemId, String key) {
        SharedItemEntity item = findAndLock(itemId, key).orElseThrow(SharedItemNotFoundException::new);

        if (item.isBlocked()) {
            throw new SharedItemLockedException();
        }

        items.delete(item);
    }

    /**
     * Moves the item into an account, and it has no end any more. Its link stays the same.
     *
     * @return false when the item does not exist, or when this is not its key
     */
    @Transactional
    public boolean moveToAccount(UUID accountId, UUID itemId, String key) {
        Optional<SharedItemEntity> item = findAndLock(itemId, key);

        item.ifPresent(found -> found.moveToAccount(accountId));

        return item.isPresent();
    }

    /** Runs in every copy of the backend. */
    @Scheduled(initialDelay = 1, fixedDelay = 60, timeUnit = TimeUnit.MINUTES)
    @Transactional
    public void deleteOld() {
        items.deleteGuestItemsThatEndedBefore(Instant.now().minus(TIME_BEFORE_DELETION));
    }

    private boolean isFree(String name) {
        return !ShareCodes.looksLikeCode(name)
                // The link /s/raj would look like it belongs to the user "raj".
                && accounts.isUsernameFree(name)
                && !items.existsByGuestName(name);
    }

    private SharedItemEntity save(SharedItemEntity item) {
        try {
            return items.saveAndFlush(item);
        } catch (DataIntegrityViolationException exception) {
            // Somebody else took the name after we looked.
            throw BrokenRule.is(UNIQUE_NAME, exception) ? new GuestNameTakenException() : exception;
        }
    }

    private Optional<SharedItemEntity> findAndLock(UUID itemId, String key) {
        return items.findAndLockByIdAndGuestKeyHash(itemId, Sha256.hash(key));
    }
}
