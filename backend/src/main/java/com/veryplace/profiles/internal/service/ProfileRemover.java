package com.veryplace.profiles.internal.service;

import com.veryplace.account.TableRemover;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/** The database deletes the links and the things together with the profile. */
@Component
class ProfileRemover extends TableRemover {

    ProfileRemover(JdbcClient jdbc) {
        super(jdbc, "profiles");
    }
}
