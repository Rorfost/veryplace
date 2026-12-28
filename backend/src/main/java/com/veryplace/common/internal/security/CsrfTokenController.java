package com.veryplace.common.internal.security;

import io.swagger.v3.oas.annotations.Operation;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Gives a new visitor the first CSRF token, for example before the sign-up.
 *
 * <p>The answer is empty. Spring Security adds the cookie with the token to every answer when the browser has none.
 */
@RestController
@RequestMapping("/api/v1/csrf-token")
class CsrfTokenController {

    @Operation(
            summary = "Get the first CSRF token",
            description =
                    "The token comes in the XSRF-TOKEN cookie. Send it back in the X-XSRF-TOKEN header with every change.")
    @GetMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void sendToken() {}
}
