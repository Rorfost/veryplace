package com.veryplace.account.internal.web;

import com.veryplace.account.internal.service.EmailVerificationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/email-verifications")
@RequiredArgsConstructor
class EmailVerificationController {

    private final EmailVerificationService verifications;

    /** Always gives the same answer, so nobody can find out who has an account. */
    @PostMapping
    @ResponseStatus(HttpStatus.ACCEPTED)
    void sendNewLink(@Valid @RequestBody CreateEmailVerificationRequest request) {
        verifications.requestNewLink(request.email());
    }

    @PostMapping("/confirm")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void confirm(@Valid @RequestBody ConfirmEmailRequest request) {
        verifications.confirm(request.token(), request.password());
    }
}
