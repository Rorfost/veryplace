package com.veryplace.community.internal.service;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

public class FollowerNotFoundException extends ApiException {

    public FollowerNotFoundException() {
        super(HttpStatus.NOT_FOUND, "FOLLOWER_NOT_FOUND", "This person does not follow you.");
    }
}
