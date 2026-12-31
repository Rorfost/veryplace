package com.veryplace.sharing.internal.visitors;

import com.veryplace.common.BackgroundJob;
import com.veryplace.common.RateLimit;
import com.veryplace.common.RateLimiter;
import com.veryplace.common.Sha256;
import com.veryplace.sharing.LinkRole;
import com.veryplace.sharing.SharedVisits;
import com.veryplace.sharing.SharingService;
import com.veryplace.sharing.Visit;
import com.veryplace.sharing.errors.VisitEndedException;
import com.veryplace.sharing.internal.persistence.SharedItemRepository;
import com.veryplace.sharing.internal.persistence.VisitRepository;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.keygen.Base64StringKeyGenerator;
import org.springframework.security.crypto.keygen.StringKeyGenerator;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
class DefaultSharedVisits implements SharedVisits {

    /** Long enough to read everything on one day. */
    private static final Duration LONGEST_VISIT = Duration.ofHours(24);

    /** Each part that the visitor opens is one request. Stops a program that loads the same thing all the time. */
    private static final RateLimit PARTS_PER_VISIT = new RateLimit("shared-visit", 600, Duration.ofMinutes(10));

    /** A collection can have hundreds of pictures, and one page shows all of them. */
    private static final RateLimit PICTURES_PER_VISIT =
            new RateLimit("shared-visit-picture", 2000, Duration.ofMinutes(10));

    private static final int KEY_BYTES = 32;
    private static final StringKeyGenerator KEYS =
            new Base64StringKeyGenerator(Base64.getUrlEncoder().withoutPadding(), KEY_BYTES);

    private final VisitRepository visits;
    private final SharedItemRepository items;
    private final SharingService sharing;
    private final RateLimiter rateLimiter;

    /**
     * Only {@link SharingService#open} may run this, because it checks if the visitor may see the item.
     *
     * @return the key of the visit
     */
    String start(UUID itemId) {
        String key = KEYS.generateKey();
        visits.save(
                Sha256.hash(key),
                Sha256.hash(pictureKeyOf(key)),
                itemId,
                Instant.now().plus(LONGEST_VISIT));

        return key;
    }

    /** Nobody can find the key of a visit with the one for its pictures. */
    static String pictureKeyOf(String key) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(Sha256.hash("pictures of " + key));
    }

    @Override
    public Visit checkPictures(String pictureKey) {
        byte[] keyHash = Sha256.hash(pictureKey);
        UUID itemId = visits.findItemIdForPictures(keyHash, Instant.now()).orElseThrow(VisitEndedException::new);

        rateLimiter.check(PICTURES_PER_VISIT, HexFormat.of().formatHex(keyHash));

        return find(itemId, false, pictureKey);
    }

    @Override
    public Visit check(String key) {
        return check(key, false);
    }

    @Override
    public Visit checkCollecting(String key) {
        return check(key, true);
    }

    private Visit check(String key, boolean collects) {
        byte[] keyHash = Sha256.hash(key);
        UUID itemId = visits.findItemId(keyHash, Instant.now()).orElseThrow(VisitEndedException::new);

        rateLimiter.check(PARTS_PER_VISIT, HexFormat.of().formatHex(keyHash));

        return find(itemId, collects, pictureKeyOf(key));
    }

    private Visit find(UUID itemId, boolean collects, String pictureKey) {
        sharing.checkStillOpen(itemId);

        return items.findById(itemId)
                // Who may only add things sees nothing else.
                .filter(item -> collects == (item.getRole() == LinkRole.COLLECT))
                .map(item -> new Visit(
                        item.getId(),
                        item.getKind(),
                        item.getAccountId(),
                        item.getContentId(),
                        item.isVisitorsCanEdit(),
                        pictureKey))
                .orElseThrow(VisitEndedException::new);
    }

    @BackgroundJob("delete-old-visits")
    @Transactional
    public void deleteOldVisits() {
        visits.deleteExpired(Instant.now());
    }
}
