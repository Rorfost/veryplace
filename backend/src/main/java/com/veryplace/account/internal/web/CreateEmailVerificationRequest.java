package com.veryplace.account.internal.web;

record CreateEmailVerificationRequest(@ValidEmail String email) {

    CreateEmailVerificationRequest {
        email = UserInput.removeSpacesAround(email);
    }
}
