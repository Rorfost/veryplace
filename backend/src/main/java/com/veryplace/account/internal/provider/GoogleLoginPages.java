package com.veryplace.account.internal.provider;

import com.veryplace.account.internal.service.GoogleLoginProblem;
import com.veryplace.common.FrontendProperties;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import lombok.RequiredArgsConstructor;

/** Opens a page of our website after a login with Google. The browser waits for a page, not for JSON. */
@RequiredArgsConstructor
class GoogleLoginPages {

    private final FrontendProperties frontend;

    void openHome(HttpServletResponse response) throws IOException {
        response.sendRedirect(frontend.addressOf("/"));
    }

    void openLogin(HttpServletResponse response, GoogleLoginProblem problem) throws IOException {
        response.sendRedirect(frontend.addressOf("/login?error=" + problem));
    }
}
