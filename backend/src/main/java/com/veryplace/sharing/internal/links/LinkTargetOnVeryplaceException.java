package com.veryplace.sharing.internal.links;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

public class LinkTargetOnVeryplaceException extends ApiException {

    LinkTargetOnVeryplaceException() {
        super(
                HttpStatus.BAD_REQUEST,
                "LINK_TARGET_ON_VERYPLACE",
                "This address is already on VeryPlace. Enter the address of another website.");
    }
}
