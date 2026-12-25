package com.veryplace.account.internal.profile;

import com.veryplace.account.internal.shared.ValidName;
import com.veryplace.common.UserInput;

/** What users may change about themselves. The email and the password need an extra check, so they are not here. */
record UpdateAccountRequest(@ValidName String name) {

    UpdateAccountRequest {
        name = UserInput.removeSpacesAround(name);
    }
}
