package com.veryplace.account.internal.provider;

import com.veryplace.account.internal.service.GoogleLoginException;
import com.veryplace.account.internal.service.GoogleLoginProblem;
import com.veryplace.account.internal.service.GoogleLoginService;
import com.veryplace.account.internal.service.GoogleUser;
import com.veryplace.common.LoginSessions;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2ErrorCodes;
import org.springframework.security.oauth2.core.endpoint.OAuth2ParameterNames;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;

/** Decides what happens when the user comes back from Google. */
@Slf4j
@RequiredArgsConstructor
class GoogleLoginResult implements AuthenticationSuccessHandler, AuthenticationFailureHandler {

    private final GoogleLoginService accounts;
    private final LoginSessions sessions;
    private final GoogleLoginPages pages;

    /** Spring has already checked that the answer is from Google, and that it belongs to this browser. */
    @Override
    public void onAuthenticationSuccess(
            HttpServletRequest request, HttpServletResponse response, Authentication authentication)
            throws IOException {

        UUID accountId;

        try {
            accountId = accounts.findOrCreateAccount(userFrom((OidcUser) authentication.getPrincipal()));
        } catch (GoogleLoginException exception) {
            pages.openLogin(response, exception.getProblem());
            return;
        }

        sessions.start(accountId, GoogleLoginAttempts.wantsToStayLoggedIn(request), request, response);
        pages.openHome(response);
    }

    @Override
    public void onAuthenticationFailure(
            HttpServletRequest request, HttpServletResponse response, AuthenticationException exception)
            throws IOException {

        String code = exception instanceof OAuth2AuthenticationException problem
                ? problem.getError().getErrorCode()
                : exception.getClass().getSimpleName();

        if (code.equals(OAuth2ErrorCodes.ACCESS_DENIED)) {
            pages.openLogin(response, GoogleLoginProblem.GOOGLE_LOGIN_CANCELLED);
            return;
        }

        // This code comes from the address, where anyone can write anything. Keep it out of the logs.
        boolean isFromTheAddress = request.getParameter(OAuth2ParameterNames.ERROR) != null;
        log.warn("Google login failed, code={}", isFromTheAddress ? "sent by the browser" : code);

        pages.openLogin(response, GoogleLoginProblem.GOOGLE_LOGIN_FAILED);
    }

    private static GoogleUser userFrom(OidcUser user) {
        // Without an email, there is also nothing that Google could have checked.
        boolean isEmailVerified = user.getEmail() != null && Boolean.TRUE.equals(user.getEmailVerified());

        return new GoogleUser(
                user.getSubject(), user.getEmail(), isEmailVerified, user.getClaimAsString("hd"), user.getFullName());
    }
}
