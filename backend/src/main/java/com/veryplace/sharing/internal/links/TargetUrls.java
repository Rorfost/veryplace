package com.veryplace.sharing.internal.links;

import com.veryplace.common.FrontendProperties;
import com.veryplace.common.WebsiteAddress;
import java.net.URI;
import java.util.Locale;
import org.springframework.stereotype.Component;

/** Checks the address behind a short link, and writes it the way a browser does. */
@Component
class TargetUrls {

    private final String ourDomain;

    TargetUrls(FrontendProperties frontend) {
        this.ourDomain = URI.create(frontend.address())
                .getHost()
                .toLowerCase(Locale.ROOT)
                .replaceFirst("^www\\.", "");
    }

    /** @param typed may start without "https://" */
    String clean(String typed) {
        refuseLongerThanAllowed(typed);

        WebsiteAddress website = WebsiteAddress.read(typed).orElseThrow(InvalidLinkTargetException::new);
        refuseOurOwn(website.domain());

        String targetUrl = website.toString();
        refuseLongerThanAllowed(targetUrl);

        return targetUrl;
    }

    /** A short link to a short link could open itself again and again. */
    private void refuseOurOwn(String domain) {
        if (domain.equals(ourDomain) || domain.endsWith("." + ourDomain)) {
            throw new LinkTargetOnVeryplaceException();
        }
    }

    private static void refuseLongerThanAllowed(String url) {
        if (url.length() > WebsiteAddress.MAX_LENGTH) {
            throw new LinkTargetTooLongException();
        }
    }
}
