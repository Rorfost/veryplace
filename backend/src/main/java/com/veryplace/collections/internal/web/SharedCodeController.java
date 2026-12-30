package com.veryplace.collections.internal.web;

import com.veryplace.collections.internal.service.SharedCollectionService;
import com.veryplace.common.ApiErrors;
import com.veryplace.common.TooManyRequestsException;
import com.veryplace.sharing.errors.SharedItemBlockedException;
import com.veryplace.sharing.errors.SharedItemExpiredException;
import com.veryplace.sharing.errors.SharedItemNotFoundException;
import com.veryplace.sharing.errors.SharedItemNotOpenYetException;
import com.veryplace.sharing.errors.SharedItemTurnedOffException;
import com.veryplace.sharing.errors.VisitEndedException;
import com.veryplace.sharing.qrcodes.QrCodeFormat;
import com.veryplace.sharing.qrcodes.QrCodes;
import io.swagger.v3.oas.annotations.Operation;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
class SharedCodeController {

    private final SharedCollectionService shared;

    @Operation(
            summary = "Get a QR code for the shared collection that I opened",
            description =
                    "Leads back to the link, for example on a printed page. Needs no login. The key comes with the opened"
                            + " collection, and opens only pictures.")
    @ApiErrors({
        VisitEndedException.class,
        SharedItemNotFoundException.class,
        SharedItemBlockedException.class,
        SharedItemTurnedOffException.class,
        SharedItemNotOpenYetException.class,
        SharedItemExpiredException.class,
        TooManyRequestsException.class
    })
    @GetMapping(path = "/api/v1/shared-pictures/{pictureKey}/qr-code", produces = "image/svg+xml")
    ResponseEntity<Resource> showSharedCode(@PathVariable String pictureKey) {
        return QrCodes.answer(shared.findCodeUrl(pictureKey), QrCodeFormat.SVG);
    }
}
