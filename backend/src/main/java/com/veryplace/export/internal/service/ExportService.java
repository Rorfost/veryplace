package com.veryplace.export.internal.service;

import com.veryplace.account.AccountExport;
import com.veryplace.account.ConfirmOwnerRequest;
import com.veryplace.common.RateLimit;
import com.veryplace.common.RateLimiter;
import com.veryplace.export.ExportName;
import com.veryplace.export.ExportPart;
import jakarta.servlet.http.HttpSession;
import java.io.OutputStream;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Gives users everything that they have here.
 *
 * <p>The browser needs a normal address for a download, and such an address cannot have a password. So the user confirms
 * first, and the login on this device remembers it for some minutes.
 */
@Service
@RequiredArgsConstructor
public class ExportService {

    /** Each one reads everything of the user, and all files from the storage. */
    private static final RateLimit PER_DAY = new RateLimit("export", 5, Duration.ofDays(1));

    /** More than one for each confirmation, because some browsers ask two times, and a download can break off. */
    private static final RateLimit DOWNLOADS_PER_DAY = new RateLimit("export-download", 20, Duration.ofDays(1));

    private static final Duration TIME_TO_START = Duration.ofMinutes(10);

    /** In milliseconds, because the login saves only simple values. */
    private static final String POSSIBLE_UNTIL = "export.possibleUntil";

    private static final ExportName README = new ExportName(List.of(), "README", ".txt");

    private final AccountExport accounts;
    private final List<ExportPart> parts;
    private final RateLimiter rateLimiter;

    /** @return until when the user can start the download on this device */
    public Instant confirm(UUID accountId, ConfirmOwnerRequest request, HttpSession login) {
        accounts.confirmOwner(accountId, request);
        rateLimiter.check(PER_DAY, accountId.toString());

        accounts.recordExport(accountId);

        Instant possibleUntil = Instant.now().plus(TIME_TO_START);
        login.setAttribute(POSSIBLE_UNTIL, possibleUntil.toEpochMilli());

        return possibleUntil;
    }

    /** Call it before {@link #write}, because later the browser cannot show an error anymore. */
    public void checkIsPossible(UUID accountId, HttpSession login) {
        if (!(login.getAttribute(POSSIBLE_UNTIL) instanceof Long possibleUntil)
                || Instant.now().toEpochMilli() > possibleUntil) {
            throw new ExportNotConfirmedException();
        }

        rateLimiter.check(DOWNLOADS_PER_DAY, accountId.toString());
    }

    /** Writes the ZIP file. It takes as long as the user needs to download it, so never keep a transaction open. */
    public void write(UUID accountId, OutputStream target) {
        var archive = new ExportArchive(target);

        archive.addText(README, ExportText.writtenAt(Instant.now()));
        archive.sendNow();

        parts.forEach(part -> part.write(accountId, archive));
        archive.finish();
    }
}
