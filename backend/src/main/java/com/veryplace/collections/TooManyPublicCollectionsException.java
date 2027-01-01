package com.veryplace.collections;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

public class TooManyPublicCollectionsException extends ApiException {

    public TooManyPublicCollectionsException() {
        super(
                HttpStatus.CONFLICT,
                "TOO_MANY_PUBLIC_COLLECTIONS",
                "You can have up to 50 collections on Discover. Take one away first.");
    }
}
