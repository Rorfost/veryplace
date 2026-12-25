package com.veryplace.sharing;

import com.veryplace.common.Browser;
import jakarta.servlet.http.HttpServletRequest;

/** What a visitor uses to open something. */
public enum Device {
    PHONE,
    TABLET,
    COMPUTER,
    UNKNOWN;

    /** An iPad often says that it is a Mac, so some tablets count as computers. */
    static Device of(HttpServletRequest request, String userAgent) {
        return switch (Browser.of(request).system()) {
            case null -> UNKNOWN;
            case "iPhone" -> PHONE;
            case "iPad" -> TABLET;
            // Only phones with Android say "Mobile".
            case "Android" -> userAgent.contains("Mobile") ? PHONE : TABLET;
            default -> COMPUTER;
        };
    }
}
