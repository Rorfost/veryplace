package com.veryplace.sharing.internal.links;

import com.veryplace.sharing.SharingService;
import com.veryplace.sharing.internal.persistence.ShortLinkEntity;
import com.veryplace.sharing.internal.persistence.ShortLinkRepository;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Keeps links to dangerous websites out, and stops them when a website becomes dangerous later.
 *
 * <p>Do not call it inside a transaction, because Google may need a moment to answer.
 */
@Component
@RequiredArgsConstructor
public class WebsiteChecks {

    /** Without an answer, the next visitors do not wait again for this long. */
    private static final Duration PAUSE = Duration.ofMinutes(1);

    private final WebRisk webRisk;
    private final ShortLinkRepository links;
    private final SharingService sharing;
    private final TransactionTemplate transaction;

    /**
     * For an address that a user wants to save.
     *
     * @return when to check it again. Empty without an answer, and then the first open checks it
     */
    Instant refuseDangerous(String targetUrl) {
        WebsiteCheck check = webRisk.check(targetUrl);

        if (check.isDangerous()) {
            throw new DangerousLinkTargetException();
        }

        return check.checkAgainAt();
    }

    /**
     * For a link that somebody opens or looks at. Asks only when the last answer is too old. Then it blocks a dangerous
     * link, and unblocks a link when its website is fine again.
     */
    public void checkAgain(UUID linkId) {
        if (!webRisk.isOn() || !isMyTurn(linkId)) {
            return;
        }

        links.findById(linkId).map(ShortLinkEntity::getTargetUrl).ifPresent(targetUrl -> {
            WebsiteCheck check = webRisk.check(targetUrl);

            if (check.hasAnswer()) {
                save(linkId, targetUrl, check);
            }
        });
    }

    /** Only one of many visitors asks and waits. The others go on with what we know. */
    private boolean isMyTurn(UUID linkId) {
        Instant now = Instant.now();

        return Boolean.TRUE.equals(transaction.execute(_ -> links.startCheck(linkId, now, now.plus(PAUSE)) == 1));
    }

    private void save(UUID linkId, String targetUrl, WebsiteCheck check) {
        transaction.executeWithoutResult(_ -> {
            // The owner may have changed the address while we asked. Then the answer is about another website.
            if (links.finishCheck(linkId, targetUrl, check.checkAgainAt()) == 1) {
                sharing.blockWhileDangerous(linkId, check.isDangerous());
            }
        });
    }
}
