package com.veryplace.feedback.errors;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

/** Only a person can give one of these reasons. The automatic check has its own. */
public class BlockReasonNeededException extends ApiException {

    public BlockReasonNeededException() {
        super(
                HttpStatus.BAD_REQUEST,
                "BLOCK_REASON_NEEDED",
                "Choose why this breaks our rules: spam, phishing or harmful.");
    }
}
