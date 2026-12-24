package com.veryplace.account.internal.google;

import lombok.Getter;

/** Not an {@code ApiException}, because the user comes from Google's page and must see one of our pages, not JSON. */
@Getter
class GoogleLoginException extends RuntimeException {

    private final GoogleLoginProblem problem;

    GoogleLoginException(GoogleLoginProblem problem) {
        super(problem.name());
        this.problem = problem;
    }
}
