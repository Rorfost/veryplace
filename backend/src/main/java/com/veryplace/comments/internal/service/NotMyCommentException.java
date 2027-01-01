package com.veryplace.comments.internal.service;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

public class NotMyCommentException extends ApiException {

    public NotMyCommentException() {
        super(
                HttpStatus.FORBIDDEN,
                "NOT_MY_COMMENT",
                "Only the person who wrote this comment and the owner of the collection can delete it.");
    }
}
