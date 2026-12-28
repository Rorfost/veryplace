package com.veryplace.common.internal.web;

import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.boot.webmvc.error.ErrorController;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/**
 * Answers errors that happen before a request reaches our controllers, such as a missing login.
 *
 * <p>It only throws the error again, so {@link ApiExceptionHandler} writes every error in the same format.
 */
@RestController
class ApiErrorController implements ErrorController {

    @RequestMapping("/error")
    void handleError(HttpServletRequest request) {
        HttpStatus status = statusOf(request);
        Throwable cause = (Throwable) request.getAttribute(RequestDispatcher.ERROR_EXCEPTION);

        throw new ResponseStatusException(status, messageFor(status), cause);
    }

    private static HttpStatus statusOf(HttpServletRequest request) {
        Object status = request.getAttribute(RequestDispatcher.ERROR_STATUS_CODE);

        // Empty when a user opens this address directly.
        return status == null ? HttpStatus.NOT_FOUND : HttpStatus.valueOf((int) status);
    }

    private static String messageFor(HttpStatus status) {
        return switch (status) {
            case UNAUTHORIZED -> "Log in to continue.";
            case FORBIDDEN -> "You are not allowed to do this.";
            case NOT_FOUND -> "This address does not exist.";
            default -> "We could not handle this request. Check it and try again.";
        };
    }
}
