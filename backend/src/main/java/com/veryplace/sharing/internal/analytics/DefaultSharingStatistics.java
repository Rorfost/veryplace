package com.veryplace.sharing.internal.analytics;

import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;

import com.veryplace.sharing.SharedItemKind;
import com.veryplace.sharing.SharedKindNumbers;
import com.veryplace.sharing.SharingNumbers;
import com.veryplace.sharing.SharingStatistics;
import com.veryplace.sharing.internal.persistence.SharedItemRepository;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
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
        Map<SharedItemKind, SharedKindNumbers> counted =
                items.countKinds(since).stream().collect(toMap(SharedKindNumbers::kind, identity()));

        // The database knows only the kinds that somebody has shared already.
        List<SharedKindNumbers> kinds = Stream.of(SharedItemKind.values())
                .map(kind -> counted.getOrDefault(kind, new SharedKindNumbers(kind, 0, 0, 0, 0)))
                .toList();

        return new SharingNumbers(kinds, items.countByAccountIdIsNull(), openCounts.countAll(since));
    }
}
