package com.veryplace.sharing.internal.access;

import com.veryplace.account.AccountService;
import com.veryplace.account.Person;
import com.veryplace.common.BrokenRule;
import com.veryplace.common.ItemsDeleted;
import com.veryplace.sharing.AccessRules;
import com.veryplace.sharing.AnalyticsResponse;
import com.veryplace.sharing.BlockReason;
import com.veryplace.sharing.LinkRole;
import com.veryplace.sharing.OpenLink;
import com.veryplace.sharing.OpenRules;
import com.veryplace.sharing.RuleChanges;
import com.veryplace.sharing.SharedItem;
import com.veryplace.sharing.SharedItemKind;
import com.veryplace.sharing.SharedItemPage;
import com.veryplace.sharing.SharedItemStatus;
import com.veryplace.sharing.SharingService;
import com.veryplace.sharing.Visitor;
import com.veryplace.sharing.errors.EditingNotPossibleException;
import com.veryplace.sharing.errors.SecretAlreadyOpenedException;
import com.veryplace.sharing.errors.ShareNameTakenException;
import com.veryplace.sharing.errors.SharedItemBlockedException;
import com.veryplace.sharing.errors.SharedItemDangerousException;
import com.veryplace.sharing.errors.SharedItemExpiredException;
import com.veryplace.sharing.errors.SharedItemLockedException;
import com.veryplace.sharing.errors.SharedItemNotFoundException;
import com.veryplace.sharing.errors.SharedItemNotOpenYetException;
import com.veryplace.sharing.errors.SharedItemTurnedOffException;
import com.veryplace.sharing.errors.SharedItemUsedUpException;
import com.veryplace.sharing.errors.TooManyLinksException;
import com.veryplace.sharing.errors.UsernameNeededException;
import com.veryplace.sharing.errors.WrongSharePasswordException;
import com.veryplace.sharing.internal.analytics.OpenCounts;
import com.veryplace.sharing.internal.persistence.SharedItemEntity;
import com.veryplace.sharing.internal.persistence.SharedItemRepository;
import com.veryplace.sharing.internal.persistence.VisitRepository;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

@Service
@RequiredArgsConstructor
class DefaultSharingService implements SharingService {

    /** The rule in the database that one user has each name only once. */
    private static final String UNIQUE_NAME = "shared_items_name_unique";

    private final SharedItemRepository items;
    private final VisitRepository visits;
    private final ShareCodes codes;
    private final AccountService accounts;
    private final SharePasswords passwords;
    private final SharingLimits limits;
    private final OpenCounts openCounts;
    private final TransactionTemplate transaction;
    private final ApplicationEventPublisher events;

    @Override
    public void checkLimits(UUID accountId) {
        limits.checkTries(accountId);
    }

    @Override
    @Transactional
    public SharedItem share(UUID accountId, SharedItemKind kind, String name, AccessRules rules) {
        return share(accountId, kind, null, name, rules);
    }

    @Override
    @Transactional
    public SharedItem share(UUID accountId, SharedItemKind kind, UUID contentId, String name, AccessRules rules) {
        return create(accountId, kind, contentId, LinkRole.MAIN, null, name, rules);
    }

    @Override
    @Transactional
    public SharedItem shareAgain(
            UUID accountId,
            SharedItemKind kind,
            UUID contentId,
            LinkRole role,
            String label,
            String name,
            AccessRules rules) {
        // Two clicks at the same moment must not make more links than allowed.
        items.lockNewItemsOf(accountId);

        if (items.findAllByAccountIdAndContentIdInOrderById(accountId, List.of(contentId))
                        .size()
                >= MAX_LINKS) {
            throw new TooManyLinksException();
        }

        return create(accountId, kind, contentId, role, label, name, rules);
    }

    private SharedItem create(
            UUID accountId,
            SharedItemKind kind,
            UUID contentId,
            LinkRole role,
            String label,
            String name,
            AccessRules rules) {
        RuleLimits.checkEndDate(rules.expiresAt());
        RuleLimits.checkOpeningDate(rules.opensAt(), rules.expiresAt());
        RuleLimits.checkOpenLimit(rules.maxOpens());
        limits.checkNewAccount(accountId);

        if (name != null) {
            checkNewName(accountId, name);
        }

        String code = codes.findFree(kind);
        String passwordHash = rules.password() == null ? null : passwords.hash(rules.password());

        SharedItemEntity item = save(new SharedItemEntity(
                        accountId, kind, contentId, code, name, rules.expiresAt(), passwordHash, rules.maxOpens())
                .withRole(role, label)
                .opensAt(rules.opensAt()));

        return describe(item);
    }

    @Override
    @Transactional
    public SharedItem shareTurnedOff(UUID accountId, SharedItemKind kind, UUID contentId) {
        var item = new SharedItemEntity(accountId, kind, contentId, codes.findFree(kind), null, null, null, null);
        item.turnOff();

        return describe(save(item));
    }

    @Override
    public OpenRules look(UUID itemId) {
        SharedItemEntity item = find(itemId);

        if (item.getStatus() == SharedItemStatus.NOT_OPEN_YET && !isOwnerGone(item)) {
            return new OpenRules(item.getOpensAt(), false, false);
        }

        refuseClosedItem(item);

        return new OpenRules(null, item.getPasswordHash() != null, item.getMaxOpens() != null);
    }

    @Override
    public void checkStillOpen(UUID itemId) {
        refuseStoppedItem(find(itemId));
    }

    @Override
    public <T> T open(UUID itemId, String password, Visitor visitor, Supplier<T> content) {
        SharedItemEntity item = find(itemId);

        refuseClosedItem(item);
        passwords.check(item, password, visitor.address());

        if (visitor.isBot() && item.getMaxOpens() == null) {
            return content.get();
        }

        Optional<T> opened =
                transaction.execute(_ -> countOpen(item, visitor) ? Optional.of(content.get()) : Optional.empty());

        return opened.orElseThrow(() -> {
            // Something changed while we checked the password. Look again to tell the visitor what it was.
            refuseClosedItem(find(itemId));

            // The item is still open, so its password is a new one.
            return new WrongSharePasswordException();
        });
    }

    @Override
    @Transactional(readOnly = true)
    public SharedItemPage findPage(UUID accountId, SharedItemKind kind, UUID cursor) {
        // One more than we show, so we know if there is another page.
        Limit limit = Limit.of(SharedItemPage.SIZE + 1);

        List<SharedItemEntity> found = cursor == null
                ? items.findNewest(accountId, kind, limit)
                : items.findOlderThan(accountId, kind, cursor, limit);

        List<SharedItem> page = describeAll(accountId, found.stream().limit(SharedItemPage.SIZE));
        UUID nextCursor = found.size() > SharedItemPage.SIZE ? page.getLast().id() : null;

        return new SharedItemPage(page, nextCursor);
    }

    @Override
    @Transactional(readOnly = true)
    public List<OpenLink> findOpen(UUID accountId, Collection<SharedItemKind> kinds) {
        String username = accounts.findUsername(accountId).orElse(null);

        return items.findAllByAccountIdAndKindInOrderByIdDesc(accountId, kinds).stream()
                .filter(item -> item.getStatus() == SharedItemStatus.ACTIVE)
                .map(item -> new OpenLink(describe(item, username), item.getKind(), item.getContentId()))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<SharedItem> findAll(UUID accountId, Collection<UUID> itemIds) {
        return describeAll(accountId, items.findAllByAccountIdAndIdIn(accountId, itemIds).stream());
    }

    @Override
    @Transactional(readOnly = true)
    public Map<UUID, SharedItem> findLinksTo(UUID accountId, Collection<UUID> contentIds) {
        List<SharedItemEntity> found = items.findMainLinksTo(accountId, contentIds);

        if (found.isEmpty()) {
            return Map.of();
        }

        String username = accounts.findUsername(accountId).orElse(null);

        return found.stream()
                .collect(Collectors.toMap(SharedItemEntity::getContentId, item -> describe(item, username)));
    }

    @Override
    @Transactional(readOnly = true)
    public List<SharedItem> findAllLinksTo(UUID accountId, UUID contentId) {
        return describeAll(
                accountId,
                items.findAllByAccountIdAndContentIdInOrderById(accountId, List.of(contentId)).stream()
                        .sorted(Comparator.comparing(SharedItemEntity::getRole)));
    }

    @Override
    @Transactional(readOnly = true)
    public Map<UUID, String> findPathsForEverybody(Collection<UUID> contentIds) {
        List<SharedItemEntity> links = items.findAllByContentIdInAndRole(contentIds, LinkRole.MAIN);
        Map<UUID, Person> owners = accounts.findPeople(
                links.stream().map(SharedItemEntity::getAccountId).distinct().toList());

        return links.stream()
                .filter(link -> owners.containsKey(link.getAccountId()))
                .map(link -> describe(link, owners.get(link.getAccountId()).username()))
                .filter(SharedItem::isForEverybody)
                .collect(Collectors.toMap(SharedItem::contentId, SharedItem::path));
    }

    @Override
    @Transactional(readOnly = true)
    public Set<UUID> findOpenAmong(UUID accountId, Collection<UUID> contentIds) {
        return items.findAllByAccountIdAndContentIdInOrderById(accountId, contentIds).stream()
                .filter(item -> item.getRole() != LinkRole.COLLECT && item.getStatus() == SharedItemStatus.ACTIVE)
                .map(SharedItemEntity::getContentId)
                .collect(Collectors.toSet());
    }

    @Override
    @Transactional(readOnly = true)
    public List<OpeningLink> findOpeningBefore(SharedItemKind kind, Instant time) {
        return items.findOpeningBetween(kind, Instant.now(), time).stream()
                .map(item -> new OpeningLink(item.getId(), item.getAccountId(), item.getContentId(), item.getOpensAt()))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<UUID> findThingOf(UUID itemId) {
        return items.findById(itemId).map(SharedItemEntity::getContentId);
    }

    @Override
    @Transactional
    public boolean closeLinksTo(UUID accountId, UUID contentId) {
        List<SharedItemEntity> open =
                items.findAllByAccountIdAndContentIdInOrderById(accountId, List.of(contentId)).stream()
                        .filter(item -> item.getStatus() == SharedItemStatus.ACTIVE
                                || item.getStatus() == SharedItemStatus.NOT_OPEN_YET)
                        .toList();
        open.forEach(SharedItemEntity::closeWithThing);

        return !open.isEmpty();
    }

    @Override
    @Transactional
    public void openLinksTo(UUID accountId, UUID contentId) {
        items.findAllByAccountIdAndContentIdInOrderById(accountId, List.of(contentId)).stream()
                .filter(SharedItemEntity::isClosedWithThing)
                .forEach(SharedItemEntity::turnOn);
    }

    @Override
    @Transactional
    public void deleteLinksTo(UUID accountId, Collection<UUID> contentIds) {
        items.deleteLinksTo(accountId, contentIds);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isAnyBlocked(Collection<UUID> itemIds) {
        return items.existsByIdInAndBlockedAtIsNotNull(itemIds);
    }

    @Override
    @Transactional(readOnly = true)
    public Set<UUID> findBlockedAmong(Collection<UUID> itemIds) {
        return items.findBlockedAmong(itemIds);
    }

    @Override
    @Transactional(readOnly = true)
    public List<UUID> findBlocked(UUID accountId) {
        return items.findBlocked(accountId);
    }

    @Override
    @Transactional(readOnly = true)
    public SharedItem find(UUID accountId, UUID itemId) {
        return items.findByIdAndAccountId(itemId, accountId)
                .map(this::describe)
                .orElseThrow(SharedItemNotFoundException::new);
    }

    @Override
    @Transactional(readOnly = true)
    public AnalyticsResponse findAnalytics(UUID accountId, UUID itemId, int days, ZoneId timeZone) {
        if (items.findByIdAndAccountId(itemId, accountId).isEmpty()) {
            throw new SharedItemNotFoundException();
        }

        return openCounts.find(itemId, days, timeZone);
    }

    @Override
    public void checkChangeLimit(UUID accountId) {
        limits.checkChanges(accountId);
    }

    @Override
    @Transactional
    public SharedItem change(UUID accountId, UUID itemId, RuleChanges changes) {
        SharedItemEntity item = findOwnAndLock(accountId, itemId);

        if (changes.name() != null) {
            rename(item, changes.name().orElse(null));
        }

        if (changes.expiresAt() != null) {
            Instant expiresAt = changes.expiresAt().orElse(null);

            RuleLimits.checkEndDate(expiresAt);
            item.changeEndDate(expiresAt);
        }

        if (changes.opensAt() != null) {
            item.changeOpeningDate(changes.opensAt().orElse(null));
        }

        if (changes.opensAt() != null || changes.expiresAt() != null) {
            RuleLimits.checkOpeningDate(item.getOpensAt(), item.getExpiresAt());
        }

        if (changes.password() != null) {
            item.changePassword(changes.password().map(passwords::hash).orElse(null));
            visits.deleteVisitsOf(itemId);
        }

        if (changes.maxOpens() != null) {
            Integer maxOpens = changes.maxOpens().orElse(null);

            RuleLimits.checkOpenLimit(maxOpens);
            item.changeOpenLimit(maxOpens);
        }

        if (changes.visitorsCanEdit() != null) {
            changeVisitorsCanEdit(item, changes.visitorsCanEdit());
        }

        if (changes.label() != null) {
            item.changeLabel(changes.label().orElse(null));
        }

        if (changes.turnedOff() != null) {
            if (changes.turnedOff()) {
                item.turnOff();
            } else {
                item.turnOn();
            }
        }

        return describe(save(item));
    }

    @Override
    @Transactional
    public void delete(UUID accountId, UUID itemId) {
        SharedItemEntity item = findOwnAndLock(accountId, itemId);
        items.delete(item);
        // The database allows only one main link at the same time.
        items.flush();

        if (item.getContentId() != null && item.getRole() == LinkRole.MAIN) {
            items.findAllByAccountIdAndContentIdInOrderById(accountId, List.of(item.getContentId())).stream()
                    .filter(other -> other.getRole() == LinkRole.EXTRA)
                    .findFirst()
                    .ifPresent(SharedItemEntity::becomeMain);
        }

        events.publishEvent(new ItemsDeleted(accountId, List.of(itemId)));
    }

    @Override
    @Transactional
    public boolean deleteUnlessBlocked(UUID itemId) {
        return items.deleteUnlessBlocked(itemId) == 1;
    }

    @Override
    @Transactional
    public void block(UUID itemId, BlockReason reason) {
        findSameThing(itemId).forEach(item -> item.block(reason));
    }

    @Override
    @Transactional
    public void unblock(UUID itemId) {
        findSameThing(itemId).forEach(SharedItemEntity::unblock);
    }

    @Override
    @Transactional
    public void blockWhileDangerous(UUID itemId, boolean isDangerous) {
        SharedItemEntity item = find(itemId);

        if (isDangerous && !item.isBlocked()) {
            item.block(BlockReason.DANGEROUS_WEBSITE);
        }

        if (!isDangerous && item.getBlockReason() == BlockReason.DANGEROUS_WEBSITE) {
            item.unblock();
        }
    }

    /** The link itself, and all others that open the same thing. */
    private List<SharedItemEntity> findSameThing(UUID itemId) {
        SharedItemEntity item = find(itemId);

        return item.getContentId() == null
                ? List.of(item)
                : items.findAllByAccountIdAndContentIdInOrderById(item.getAccountId(), List.of(item.getContentId()));
    }

    private static void changeVisitorsCanEdit(SharedItemEntity item, boolean canEdit) {
        boolean isPossible = item.getRole() != LinkRole.COLLECT
                && (item.getKind() == SharedItemKind.NOTE || item.getKind() == SharedItemKind.COLLECTION);

        if (canEdit && !isPossible) {
            throw new EditingNotPossibleException();
        }

        item.changeVisitorsCanEdit(canEdit);
    }

    private void rename(SharedItemEntity item, String name) {
        if (name != null && !name.equals(item.getName())) {
            checkNewName(item.getAccountId(), name);
        }

        item.rename(name);
    }

    private void checkNewName(UUID accountId, String name) {
        // The name comes after the username in the link.
        usernameOf(accountId);

        if (items.existsByAccountIdAndName(accountId, name)) {
            throw new ShareNameTakenException();
        }
    }

    /** Asks for the username only one time. */
    private List<SharedItem> describeAll(UUID accountId, Stream<SharedItemEntity> found) {
        String username = accounts.findUsername(accountId).orElse(null);

        return found.map(item -> describe(item, username)).toList();
    }

    private SharedItem describe(SharedItemEntity item) {
        return describe(item, item.getName() == null ? null : usernameOf(item.getAccountId()));
    }

    private static SharedItem describe(SharedItemEntity item, String username) {
        String name = item.getName();
        String path = name == null ? item.getPublicPath() : "/s/" + username + "/" + name;

        return new SharedItem(
                item.getId(),
                path,
                "/s/" + item.getCode(),
                name,
                item.getStatus(),
                item.getBlockReason(),
                item.getOpensAt(),
                item.getExpiresAt(),
                item.getPasswordHash() != null,
                item.getMaxOpens(),
                item.getOpenCount(),
                item.isVisitorsCanEdit(),
                item.getCreatedAt(),
                item.getRole(),
                item.getLabel(),
                item.getContentId());
    }

    private String usernameOf(UUID accountId) {
        return accounts.findUsername(accountId).orElseThrow(UsernameNeededException::new);
    }

    private SharedItemEntity save(SharedItemEntity item) {
        try {
            return items.saveAndFlush(item);
        } catch (DataIntegrityViolationException exception) {
            // Another tab took the name after we looked.
            throw BrokenRule.is(UNIQUE_NAME, exception) ? new ShareNameTakenException() : exception;
        }
    }

    private SharedItemEntity find(UUID itemId) {
        return items.findById(itemId).orElseThrow(SharedItemNotFoundException::new);
    }

    /** For changes of the owner. The lock makes sure that nobody changes an item while VeryPlace blocks it. */
    private SharedItemEntity findOwnAndLock(UUID accountId, UUID itemId) {
        SharedItemEntity item =
                items.findAndLockByIdAndAccountId(itemId, accountId).orElseThrow(SharedItemNotFoundException::new);

        if (item.isBlocked()) {
            throw new SharedItemLockedException();
        }

        return item;
    }

    private void refuseClosedItem(SharedItemEntity item) {
        refuseStoppedItem(item);

        if (item.getStatus() == SharedItemStatus.USED_UP) {
            throw item.getKind() == SharedItemKind.SECRET
                    ? new SecretAlreadyOpenedException()
                    : new SharedItemUsedUpException();
        }
    }

    /** Everything that closes an item, only not the limit for opens. */
    private void refuseStoppedItem(SharedItemEntity item) {
        if (!item.isBlocked() && isOwnerGone(item)) {
            throw new SharedItemTurnedOffException();
        }

        switch (item.getStatus()) {
            case ACTIVE, USED_UP -> {}
            case BLOCKED ->
                throw item.getBlockReason() == BlockReason.DANGEROUS_WEBSITE
                        ? new SharedItemDangerousException()
                        : new SharedItemBlockedException();
            case TURNED_OFF -> throw new SharedItemTurnedOffException();
            case NOT_OPEN_YET -> throw new SharedItemNotOpenYetException();
            case EXPIRED -> throw new SharedItemExpiredException();
        }
    }

    /** The account service does not find a deleted account, but finds it again after a restore. */
    private boolean isOwnerGone(SharedItemEntity item) {
        return !item.isFromGuest() && accounts.findById(item.getAccountId()).isEmpty();
    }

    /** Checks the rules once more in the database, so two people cannot both use the last open. */
    private boolean countOpen(SharedItemEntity item, Visitor visitor) {
        boolean isAllowed = items.countOpen(item.getId(), item.getPasswordHash(), Instant.now()) == 1;

        // Only one person opens a secret. So its numbers would say something about this person.
        if (isAllowed && item.getKind() != SharedItemKind.SECRET) {
            openCounts.add(item.getId(), visitor);
        }

        return isAllowed;
    }
}
