package com.veryplace.account.internal.web;

import com.veryplace.account.internal.service.RegistrationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/accounts")
@RequiredArgsConstructor
class AccountController {

    private final RegistrationService registration;

    /** The answer is empty on purpose, and the same for a used email. See {@link RegistrationService#register}. */
    @PostMapping
    @ResponseStatus(HttpStatus.ACCEPTED)
    void createAccount(@Valid @RequestBody CreateAccountRequest request) {
        registration.register(request.email(), request.name(), request.password());
    }
}
