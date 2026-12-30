import { NextResponse, type NextRequest } from "next/server";
import { isHiddenPage } from "@/features/account/session/is-hidden-page";
import { findRedirect } from "@/features/account/session/page-redirect";
import { checkProfileAddress } from "@/features/public-profile/page/find-profile";
import {
    FOUND_ITEM_HEADER,
    writeFoundItem,
    findSharedItem,
    type FoundItem,
} from "@/features/sharing/visitor/find-shared-item";
import { isInsidePage } from "@/lib/page-address";

/**
 * Tells the browser what a page may load and run. Every visit gets a new random code (a "nonce"),
 * and Next.js puts it on our own scripts. A script that someone hides in a note does not have it,
 * so the browser refuses to run it.
 */
function contentSecurityPolicy(nonce: string) {
    const isDevelopment = process.env.NODE_ENV === "development";

    const scripts = [
        "'self'",
        `'nonce-${nonce}'`,
        // Our scripts may load more of our scripts.
        "'strict-dynamic'",
        // React needs this for its error messages while we develop.
        ...(isDevelopment ? ["'unsafe-eval'"] : []),
    ];

    return [
        "default-src 'self'",
        `script-src ${scripts.join(" ")}`,
        // Dialogs and other parts set their position with inline styles.
        "style-src 'self' 'unsafe-inline'",
        // "blob:" is a picture that the user has just chosen, before it is sent to us.
        "img-src 'self' blob:",
        "object-src 'none'",
        "base-uri 'none'",
        "form-action 'self'",
        "frame-ancestors 'none'",
    ].join("; ");
}

function isUnknown(item: FoundItem | undefined) {
    return (
        item !== undefined &&
        "problem" in item &&
        item.problem === "SHARED_ITEM_NOT_FOUND"
    );
}

/**
 * A browser can load a page before the click, so it opens faster. A shared link would then count a
 * visit that maybe never happens.
 */
function isBeforeTheClick({ headers, nextUrl }: NextRequest) {
    return (
        isInsidePage(nextUrl.pathname, "/s") &&
        headers.get("Sec-Purpose")?.startsWith("prefetch")
    );
}

/** Next.js runs this before it makes a page. */
export async function proxy(request: NextRequest) {
    if (isBeforeTheClick(request)) {
        // With this status, the browser asks again at the real click.
        return new NextResponse(null, {
            status: 503,
            headers: { "Cache-Control": "no-store" },
        });
    }

    const otherPage = await findRedirect(request);

    if (otherPage) {
        return NextResponse.redirect(new URL(otherPage, request.url));
    }

    const profile = await checkProfileAddress(request);

    if (typeof profile === "object") {
        return NextResponse.redirect(new URL(profile.path, request.url));
    }

    const sharedItem = await findSharedItem(request);

    if (sharedItem && "targetUrl" in sharedItem && sharedItem.targetUrl) {
        // Only for this visit. The browser must ask again, because the link can be turned off.
        return NextResponse.redirect(sharedItem.targetUrl, {
            status: 307,
            headers: { "Cache-Control": "no-store" },
        });
    }

    const nonce = Buffer.from(crypto.randomUUID()).toString("base64");
    const policy = contentSecurityPolicy(nonce);

    // For the page: Next.js reads the code from the policy, and our layout from "x-nonce". A layout
    // cannot ask for its own address, so private pages read it from "x-page".
    const headers = new Headers(request.headers);
    headers.set("x-nonce", nonce);
    headers.set("x-page", request.nextUrl.pathname + request.nextUrl.search);
    headers.set("Content-Security-Policy", policy);

    if (sharedItem) {
        headers.set(FOUND_ITEM_HEADER, writeFoundItem(sharedItem));
    }

    const isMissing =
        profile === "nobody" ||
        isUnknown(sharedItem) ||
        (await isHiddenPage(request));

    const response = isMissing
        ? // No page has the address "/s", so Next.js shows "not-found.tsx" with the status 404.
          NextResponse.rewrite(new URL("/s", request.url), {
              request: { headers },
          })
        : NextResponse.next({ request: { headers } });

    response.headers.set("Content-Security-Policy", policy);

    return response;
}

export const config = {
    // Only pages need this. The backend sets its own policy for the API.
    matcher: ["/((?!api/|_next/static|_next/image).*)"],
};
