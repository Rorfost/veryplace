package com.veryplace.sharing.internal.links;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

public class DangerousLinkTargetException extends ApiException {

    DangerousLinkTargetException() {
        super(
                HttpStatus.BAD_REQUEST,
                "LINK_TARGET_DANGEROUS",
                "This website may be dangerous, so we cannot make a short link for it.");
    }
}
