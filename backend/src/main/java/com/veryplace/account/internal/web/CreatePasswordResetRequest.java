package com.veryplace.account.internal.web;

record CreatePasswordResetRequest(@ValidEmail String email) {

    CreatePasswordResetRequest {
        email = UserInput.removeSpacesAround(email);
    }
}
