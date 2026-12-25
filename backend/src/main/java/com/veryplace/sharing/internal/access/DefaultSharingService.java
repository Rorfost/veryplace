package com.veryplace.sharing.internal.access;

import com.veryplace.account.AccountService;
import com.veryplace.sharing.AccessRules;
import com.veryplace.sharing.BlockReason;
import com.veryplace.sharing.OpenRules;
import com.veryplace.sharing.SharedItem;
import com.veryplace.sharing.SharedItemKind;
import com.veryplace.sharing.SharingService;
import com.veryplace.sharing.internal.persistence.SharedItemEntity;
import com.veryplace.sharing.internal.persistence.SharedItemRepository;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

@Service
@RequiredArgsConstructor
class DefaultSharingService implements SharingService {

    private static final int MAX_CODE_TRIES = 10;

    private static final Duration MIN_LIFETIME = Duration.ofMinutes(1);

    /** Finds typing mistakes, such as 2062 instead of 2026. */
    private static final int MAX_LIFETIME_IN_YEARS = 10;

    private static final int MAX_OPEN_LIMIT = 1_000_000;

    /** The rule in the database that one user has each name only once. */
    private static final String UNIQUE_NAME = "shared_items_name_unique";

    private final SharedItemRepository items;
    private final ShareCodes codes;
    private final AccountService accounts;
    private final SharePasswords passwords;
    private final SharingLimits limits;
    private final TransactionTemplate transaction;

    @Override
    public void checkLimits(UUID accountId) {
        limits.checkTries(accountId);
    }

    @Override
    @Transactional
    public SharedItem share(UUID accountId, SharedItemKind kind, String name, AccessRules rules) {
        checkEndDate(rules.expiresAt());
        checkOpenLimit(rules.maxOpens());
        limits.checkNewAccount(accountId);

        String code = findFreeCode(kind);
        String path = name == null ? "/s/" + code : "/s/" + usernameOf(accountId) + "/" + name;

        if (name != null && items.existsByAccountIdAndName(accountId, name)) {
            throw new ShareNameTakenException();
        }

        String passwordHash = rules.password() == null ? null : passwords.hash(rules.password());

        SharedItemEntity item = save(
                new SharedItemEntity(accountId, kind, code, name, rules.expiresAt(), passwordHash, rules.maxOpens()));

        return new SharedItem(item.getId(), path, item.getCreatedAt());
    }

    @Override
    public OpenRules look(UUID itemId) {
        SharedItemEntity item = find(itemId);

        refuseClosedItem(item);

        return new OpenRules(item.getPasswordHash() != null, item.getMaxOpens() != null);
    }

    @Override
    public void open(UUID itemId, String password, String visitorAddress) {
        SharedItemEntity item = find(itemId);

        refuseClosedItem(item);
        passwords.check(item, password, visitorAddress);

        if (!countOpen(item)) {
            // Something changed while we checked the password. Look again to tell the visitor what it was.
            refuseClosedItem(find(itemId));

            // The item is still open, so its password is a new one.
            throw new WrongSharePasswordException();
        }
    }

    @Override
    @Transactional
    public void turnOff(UUID accountId, UUID itemId) {
        findOwn(accountId, itemId).turnOff();
    }

    @Override
    @Transactional
    public void turnOn(UUID accountId, UUID itemId) {
        findOwn(accountId, itemId).turnOn();
    }

    @Override
    @Transactional
    public void block(UUID itemId, BlockReason reason) {
        find(itemId).block(reason);
    }

    @Override
    @Transactional
    public void unblock(UUID itemId) {
        find(itemId).unblock();
    }

    private static void checkEndDate(Instant expiresAt) {
        if (expiresAt == null) {
            return;
        }

        Instant now = Instant.now();
        Instant first = now.plus(MIN_LIFETIME);
        Instant last =
                now.atOffset(ZoneOffset.UTC).plusYears(MAX_LIFETIME_IN_YEARS).toInstant();

        if (expiresAt.isBefore(first) || expiresAt.isAfter(last)) {
            throw new InvalidEndDateException();
        }
    }

    private static void checkOpenLimit(Integer maxOpens) {
        if (maxOpens != null && (maxOpens < 1 || maxOpens > MAX_OPEN_LIMIT)) {
            throw new InvalidOpenLimitException();
        }
    }

    private String usernameOf(UUID accountId) {
        return accounts.findUsername(accountId).orElseThrow(UsernameNeededException::new);
    }

    private SharedItemEntity save(SharedItemEntity item) {
        try {
            return items.saveAndFlush(item);
        } catch (DataIntegrityViolationException exception) {
            // Another tab took the name after we looked.
            if (exception.getCause() instanceof ConstraintViolationException broken
                    && UNIQUE_NAME.equals(broken.getConstraintName())) {
                throw new ShareNameTakenException();
            }

            throw exception;
        }
    }

    // Two items can still get the same code at the same moment. Then the database refuses the second one.
    private String findFreeCode(SharedItemKind kind) {
        return Stream.generate(() -> codes.next(kind.getCodeLength()))
                .limit(MAX_CODE_TRIES)
                .filter(code -> !items.existsByCode(code))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Found no free code for a new " + kind));
    }

    private SharedItemEntity find(UUID itemId) {
        return items.findById(itemId).orElseThrow(SharedItemNotFoundException::new);
    }

    private SharedItemEntity findOwn(UUID accountId, UUID itemId) {
        return items.findByIdAndAccountId(itemId, accountId).orElseThrow(SharedItemNotFoundException::new);
    }

    private void refuseClosedItem(SharedItemEntity item) {
        if (item.isBlocked()) {
            throw new SharedItemBlockedException();
        }

        if (item.isTurnedOff() || isOwnerGone(item)) {
            throw new SharedItemTurnedOffException();
        }

        if (item.isExpired()) {
            throw new SharedItemExpiredException();
        }

        if (item.isUsedUp()) {
            throw new SharedItemUsedUpException();
        }
    }

    /** The account service does not find a deleted account, but finds it again after a restore. */
    private boolean isOwnerGone(SharedItemEntity item) {
        return accounts.findById(item.getAccountId()).isEmpty();
    }

    /** Checks the rules once more in the database, so two people cannot both use the last open. */
    private boolean countOpen(SharedItemEntity item) {
        return transaction.execute(_ -> items.countOpen(item.getId(), item.getPasswordHash(), Instant.now())) == 1;
    }
}
