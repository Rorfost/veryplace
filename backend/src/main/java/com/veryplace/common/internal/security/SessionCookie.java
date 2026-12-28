package com.veryplace.common.internal.security;

import jakarta.servlet.http.HttpServletRequest;
import java.time.Duration;
import java.util.List;
import org.springframework.session.web.http.DefaultCookieSerializer;

/** The cookie with the session ID. It ends when the browser closes, unless the user wants to stay logged in. */
class SessionCookie extends DefaultCookieSerializer {

    static final Duration LONG_LOGIN = Duration.ofDays(30);

    private static final String HEALTH_ADDRESS = "/api/v1/health";
    private static final String KEEP = SessionCookie.class.getName() + ".keep";

    SessionCookie() {
        // Browsers accept a "__Host-" cookie only over HTTPS and only from this exact address.
        setCookieName("__Host-session");
        setCookiePath("/");
        setUseSecureCookie(true);

        setUseHttpOnlyCookie(true);
        setSameSite("Lax");
    }

    /** Only for the answer to this request, which creates the cookie. */
    static void keepAfterBrowserCloses(HttpServletRequest request) {
        request.setAttribute(KEEP, true);
    }

    /**
     * The logins are in the database. The health addresses must also answer while it is away, so for them nobody is
     * logged in.
     */
    @Override
    public List<String> readCookieValues(HttpServletRequest request) {
        return request.getRequestURI().startsWith(HEALTH_ADDRESS) ? List.of() : super.readCookieValues(request);
    }

    @Override
    public void writeCookieValue(CookieValue cookie) {
        if (cookie.getRequest().getAttribute(KEEP) != null) {
            cookie.setCookieMaxAge((int) LONG_LOGIN.toSeconds());
        }

        super.writeCookieValue(cookie);
    }
}
