package com.veryplace.sharing.internal.links;

import com.veryplace.common.BackgroundJob;
import com.veryplace.common.Sha256;
import com.veryplace.sharing.SharedWebsites;
import com.veryplace.sharing.internal.access.SharingLimits;
import com.veryplace.sharing.internal.persistence.WebsiteCheckRepository;
import java.time.Duration;
import java.time.Instant;
import java.util.Collection;
import java.util.HexFormat;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Gatherers;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Remembers each answer, because many people can look at the same collection on one day. */
@Service
@RequiredArgsConstructor
class DefaultSharedWebsites implements SharedWebsites {

    /** A visitor waits for the answers. When there are more websites, the next visitor asks for the rest. */
    private static final int MAX_AT_ONCE = 100;

    private static final int AT_THE_SAME_TIME = 20;

    /** Without an answer, the next visitors do not wait again for this long. */
    private static final Duration PAUSE = Duration.ofMinutes(10);

    private static final Duration KEPT_FOR = Duration.ofDays(30);

    private final SharingLimits limits;
    private final WebRisk webRisk;
    private final WebsiteCheckRepository checks;

    @Override
    public void checkAgain(Collection<String> addresses) {
        if (!webRisk.isOn() || addresses.isEmpty()) {
            return;
        }

        Instant now = Instant.now();
        Map<String, String> addressOfHash = byHash(addresses);
        Set<String> known = checks.findKnown(addressOfHash.keySet(), now);

        addressOfHash.entrySet().stream()
                .filter(website -> !known.contains(website.getKey()))
                .limit(MAX_AT_ONCE)
                .gather(Gatherers.mapConcurrent(
                        AT_THE_SAME_TIME, website -> Map.entry(website.getKey(), webRisk.check(website.getValue()))))
                .forEach(answer -> save(answer.getKey(), answer.getValue(), now));
    }

    @Override
    public Set<String> findDangerous(Collection<String> addresses) {
        if (!webRisk.isOn() || addresses.isEmpty()) {
            return Set.of();
        }

        Set<String> dangerous = checks.findDangerous(byHash(addresses).keySet());

        return addresses.stream()
                .filter(address -> dangerous.contains(hashOf(address)))
                .collect(Collectors.toSet());
    }

    @Override
    public int findMaxOf(UUID ownerId) {
        return limits.findMaxWebsites(ownerId);
    }

    /** Keeps old answers for some time. When Google does not answer, a dangerous website must stay hidden. */
    @BackgroundJob("delete-old-website-checks")
    @Transactional
    public void deleteOldChecks() {
        checks.deleteOlderThan(Instant.now().minus(KEPT_FOR));
    }

    private void save(String hash, WebsiteCheck check, Instant now) {
        if (check.hasAnswer()) {
            checks.save(hash, check.isDangerous(), check.checkAgainAt());
        } else {
            checks.pause(hash, now.plus(PAUSE));
        }
    }

    private static Map<String, String> byHash(Collection<String> addresses) {
        return addresses.stream()
                .distinct()
                .collect(Collectors.toMap(DefaultSharedWebsites::hashOf, Function.identity(), (first, _) -> first));
    }

    /** Google sees only this part, so the answer is the same for all addresses with it. */
    private static String hashOf(String address) {
        return HexFormat.of().formatHex(Sha256.hash(WebRisk.withoutPrivateParts(address)));
    }
}
