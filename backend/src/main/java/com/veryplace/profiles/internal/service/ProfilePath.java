package com.veryplace.profiles.internal.service;

/** The address of a page on our website, such as "/u/raj". Everything else that people share starts with "/s/". */
final class ProfilePath {

    private ProfilePath() {}

    static String of(String username) {
        return "/u/" + username;
    }
}
