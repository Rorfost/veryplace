package com.veryplace.sharing.internal.visitors;

import com.veryplace.common.ApiErrors;
import com.veryplace.common.TooManyRequestsException;
import com.veryplace.sharing.Visitor;
import com.veryplace.sharing.errors.SecretAlreadyOpenedException;
import com.veryplace.sharing.errors.SharePasswordNeededException;
import com.veryplace.sharing.errors.SharedItemBlockedException;
import com.veryplace.sharing.errors.SharedItemDangerousException;
import com.veryplace.sharing.errors.SharedItemExpiredException;
import com.veryplace.sharing.errors.SharedItemNotFoundException;
import com.veryplace.sharing.errors.SharedItemNotOpenYetException;
import com.veryplace.sharing.errors.SharedItemTurnedOffException;
import com.veryplace.sharing.errors.SharedItemUsedUpException;
import com.veryplace.sharing.errors.WrongSharePasswordException;
import com.veryplace.sharing.internal.persistence.SharedItemEntity;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * What people see who got a link. Nobody needs a login here, so never show anything about the owner.
 *
 * <p>These addresses are only for visitors. The owner works with "/links" and the other things.
 */
@RestController
@RequestMapping("/api/v1/shared-items")
@RequiredArgsConstructor
class VisitorController {

    private static final String LOOK_DESCRIPTION =
            "Needs no login. A short link without a password and without a limit opens at once: targetUrl is the page, and"
                    + " this counts as one open. A bot, such as the preview of a chat app, does not count. A link that somebody"
                    + " made without an account does not open at once: website says where it goes. Everything else"
                    + " says only what it is and what the visitor needs, and nothing counts. A file without a password also"
                    + " shows its name and size. A link that opens later says only when. Capital letters are fine."
                    + " After 100 links that do not exist in 10 minutes, the visitor must wait.";

    private static final String OPEN_DESCRIPTION =
            "Needs no login. Checks the password, counts one open and gives back the content: targetUrl for a short link,"
                    + " text for a text, encryptedText for a secret, file for a file, note for a note as it is now, and"
                    + " collection for a collection, with the key to everything in it. A secret is deleted with this."
                    + " A wrong password does not count as an open. After 10 wrong ones in 15 minutes, the visitor must wait."
                    + " A file can also answer FILES_OFF and DOWNLOAD_LIMIT_REACHED, like its download.";

    private final SharedItemFinder items;
    private final VisitorService visitors;

    @Operation(summary = "Look at a shared item, with its code or the name of a guest", description = LOOK_DESCRIPTION)
    @ApiErrors({
        SharedItemNotFoundException.class,
        SharedItemBlockedException.class,
        SharedItemDangerousException.class,
        SharedItemTurnedOffException.class,
        SharedItemNotOpenYetException.class,
        SharedItemExpiredException.class,
        SharedItemUsedUpException.class,
        SecretAlreadyOpenedException.class,
        TooManyRequestsException.class
    })
    @GetMapping("/{code}")
    SharedItemResponse lookWithCode(@PathVariable String code, HttpServletRequest request) {
        Visitor visitor = Visitor.of(request);

        return visitors.look(items.findByCode(code, visitor.address()), visitor);
    }

    @Operation(
            summary = "Look at a shared item, with its own name",
            description = LOOK_DESCRIPTION + " An old username of the owner works too.")
    @ApiErrors({
        SharedItemNotFoundException.class,
        SharedItemBlockedException.class,
        SharedItemDangerousException.class,
        SharedItemTurnedOffException.class,
        SharedItemNotOpenYetException.class,
        SharedItemExpiredException.class,
        SharedItemUsedUpException.class,
        SecretAlreadyOpenedException.class,
        TooManyRequestsException.class
    })
    @GetMapping("/{username}/{name}")
    SharedItemResponse lookWithName(
            @PathVariable String username, @PathVariable String name, HttpServletRequest request) {
        Visitor visitor = Visitor.of(request);

        return visitors.look(items.findByName(username, name, visitor.address()), visitor);
    }

    @Operation(summary = "Open a shared item, with its code or the name of a guest", description = OPEN_DESCRIPTION)
    @ApiErrors({
        SharedItemNotFoundException.class,
        SharedItemBlockedException.class,
        SharedItemDangerousException.class,
        SharedItemTurnedOffException.class,
        SharedItemNotOpenYetException.class,
        SharedItemExpiredException.class,
        SharedItemUsedUpException.class,
        SecretAlreadyOpenedException.class,
        SharePasswordNeededException.class,
        WrongSharePasswordException.class,
        TooManyRequestsException.class
    })
    @PostMapping("/{code}/opens")
    OpenedItemResponse openWithCode(
            @PathVariable String code, @Valid @RequestBody OpenRequest body, HttpServletRequest request) {
        Visitor visitor = Visitor.of(request).comingFrom(body.referrer());
        SharedItemEntity item = items.findByCode(code, visitor.address());

        return visitors.open(item, body.password(), visitor);
    }

    @Operation(summary = "Open a shared item, with its own name", description = OPEN_DESCRIPTION)
    @ApiErrors({
        SharedItemNotFoundException.class,
        SharedItemBlockedException.class,
        SharedItemDangerousException.class,
        SharedItemTurnedOffException.class,
        SharedItemNotOpenYetException.class,
        SharedItemExpiredException.class,
        SharedItemUsedUpException.class,
        SecretAlreadyOpenedException.class,
        SharePasswordNeededException.class,
        WrongSharePasswordException.class,
        TooManyRequestsException.class
    })
    @PostMapping("/{username}/{name}/opens")
    OpenedItemResponse openWithName(
            @PathVariable String username,
            @PathVariable String name,
            @Valid @RequestBody OpenRequest body,
            HttpServletRequest request) {
        Visitor visitor = Visitor.of(request).comingFrom(body.referrer());
        SharedItemEntity item = items.findByName(username, name, visitor.address());

        return visitors.open(item, body.password(), visitor);
    }
}
