package com.veryplace.controls;

import lombok.RequiredArgsConstructor;

/** A part of the app that the admin can turn off for a time, for example during an attack. The database uses the names. */
@RequiredArgsConstructor
public enum AppSwitch {
    SIGN_UP("New accounts"),
    GUEST_SHARING("Sharing without an account"),
    UPLOADS("New files");

    private final String title;

    /** For the history of the admin. */
    public String title() {
        return title;
    }
}
