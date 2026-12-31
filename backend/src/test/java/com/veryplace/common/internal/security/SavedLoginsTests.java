package com.veryplace.common.internal.security;

import static org.assertj.core.api.Assertions.assertThat;

import com.veryplace.AppTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.session.Session;
import org.springframework.session.SessionRepository;

/** How the database keeps a login. */
@AppTest
class SavedLoginsTests {

    @Autowired
    SessionRepository<? extends Session> logins;

    @Test
    void twoRequestsAtTheSameTimeCanSaveTheSame() {
        saveTheSameInTwoRequests(logins);
    }

    private static <S extends Session> void saveTheSameInTwoRequests(SessionRepository<S> logins) {
        S login = logins.createSession();
        logins.save(login);

        S first = logins.findById(login.getId());
        S second = logins.findById(login.getId());
        first.setAttribute("day", "Monday");
        second.setAttribute("day", "Tuesday");
        logins.save(first);
        logins.save(second);

        assertThat(logins.findById(login.getId()).<String>getAttribute("day")).isEqualTo("Tuesday");
    }
}
