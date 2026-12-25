package com.veryplace.sharing.internal.access;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

/** Also when the owner deleted the account. Visitors must not learn that. */
public class SharedItemTurnedOffException extends ApiException {

    SharedItemTurnedOffException() {
        super(
                HttpStatus.GONE,
                "SHARED_ITEM_TURNED_OFF",
                "This link is turned off. Ask the person who sent it for a new one.");
    }
}
