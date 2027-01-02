import type { components } from "@/lib/api-types";
import { isInsidePage } from "@/lib/page-address";

export type Visit = components["schemas"]["CountVisitRequest"];

const LOGIN_PAGES = [
    "/login",
    "/signup",
    "/confirm-email",
    "/forgot-password",
    "/reset-password",
    "/restore-account",
    "/undo-email-change",
    "/account-deleted",
];

/** Public pages that belong to no other group. */
const OTHER_PAGES = [
    "/privacy",
    "/terms",
    "/developers",
    "/download",
    "/report",
    "/share",
    "/stop-following",
    "/incoming",
];

const SEARCH =
    /(^|\.)(google|bing|duckduckgo|yahoo|ecosia|brave|startpage|yandex|baidu|qwant)(\.[a-z]{2,3}){1,2}$/;

const SOCIAL =
    /(^|\.)(facebook|instagram|linkedin|reddit|pinterest|youtube|tiktok|twitter|threads|discord|whatsapp|telegram|tumblr|x)\.(com|net|org)$|(^|\.)(t\.co|lnkd\.in|youtu\.be|t\.me|news\.ycombinator\.com)$/;

/** Only the kind of page, because the address of a page can be a private link. */
function areaOf(pathname: string): Visit["area"] {
    const isIn = (page: string) => isInsidePage(pathname, page);

    if (pathname === "/") {
        return "HOME";
    }

    if (isIn("/s")) {
        return "SHARED";
    }

    if (isIn("/u")) {
        return "PROFILE";
    }

    if (LOGIN_PAGES.some(isIn)) {
        return "LOGIN";
    }

    return OTHER_PAGES.some(isIn) ? "OTHER" : "APP";
}

/** Only the kind of website. We never send its name. */
function sourceOf(referrer: string): Visit["source"] {
    if (referrer === "") {
        return "DIRECT";
    }

    const { hostname } = new URL(referrer);

    if (SEARCH.test(hostname)) {
        return "SEARCH";
    }

    return SOCIAL.test(hostname) ? "SOCIAL" : "OTHER_WEBSITE";
}

/** What the counter gets: three words. Nothing in them says who the visitor is. */
export function describeVisit(
    pathname: string,
    referrer: string,
    isPhone: boolean,
): Visit {
    return {
        area: areaOf(pathname),
        device: isPhone ? "PHONE" : "COMPUTER",
        source: sourceOf(referrer),
    };
}
