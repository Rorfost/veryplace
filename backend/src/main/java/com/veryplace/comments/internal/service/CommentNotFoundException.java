package com.veryplace.comments.internal.service;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

public class CommentNotFoundException extends ApiException {

    public CommentNotFoundException() {
        super(HttpStatus.NOT_FOUND, "COMMENT_NOT_FOUND", "This comment does not exist.");
    }
}
