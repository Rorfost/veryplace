package com.veryplace.sharing.internal.analytics;

import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;

import com.veryplace.sharing.SharedItemKind;
import com.veryplace.sharing.SharedKindNumbers;
import com.veryplace.sharing.SharingNumbers;
import com.veryplace.sharing.SharingStatistics;
import com.veryplace.sharing.SharingTotals;
import com.veryplace.sharing.UserSharingNumbers;
import com.veryplace.sharing.internal.persistence.SharedItemRepository;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
class DefaultSharingStatistics implements SharingStatistics {

    private final SharedItemRepository items;
    private final OpenCounts openCounts;

    @Override
    @Transactional(readOnly = true)
    public SharingNumbers count(Instant since) {
        return new SharingNumbers(
                withEveryKind(items.countKinds(since)),
                items.countByAccountIdIsNull(),
                openCounts.countAll(since, Instant.now()));
    }

    @Override
    @Transactional(readOnly = true)
    public long countNewItems(Instant from, Instant to) {
        return items.countByCreatedAtGreaterThanEqualAndCreatedAtLessThan(from, to);
    }

    @Override
    @Transactional(readOnly = true)
    public long countOpens(Instant from, Instant to) {
        return openCounts.countAll(from, to);
    }

    @Override
    @Transactional(readOnly = true)
    public UserSharingNumbers countOf(UUID accountId, Instant since) {
        return new UserSharingNumbers(
                withEveryKind(items.countKindsOf(accountId, since)), openCounts.countAllOf(accountId, since));
    }

    @Override
    @Transactional(readOnly = true)
    public List<SharingTotals> countTotals(Collection<UUID> accountIds) {
        return items.countTotals(accountIds);
    }

    @Override
    @Transactional(readOnly = true)
    public List<UUID> findMostOpenedUsers(int max) {
        return items.findMostOpenedOwners(Limit.of(max));
    }

    /** The database knows only the kinds that somebody has shared already. */
    private static List<SharedKindNumbers> withEveryKind(List<SharedKindNumbers> found) {
        Map<SharedItemKind, SharedKindNumbers> counted =
                found.stream().collect(toMap(SharedKindNumbers::kind, identity()));

        return Stream.of(SharedItemKind.values())
                .map(kind -> counted.getOrDefault(kind, new SharedKindNumbers(kind, 0, 0, 0, 0)))
                .toList();
    }
}
