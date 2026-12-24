import { NextResponse, type NextRequest } from "next/server";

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
        "object-src 'none'",
        "base-uri 'none'",
        "form-action 'self'",
        "frame-ancestors 'none'",
    ].join("; ");
}

/** Next.js runs this before it makes a page. */
export function proxy(request: NextRequest) {
    const nonce = Buffer.from(crypto.randomUUID()).toString("base64");
    const policy = contentSecurityPolicy(nonce);

    // For the page: Next.js reads the code from the policy, and our layout from "x-nonce".
    const headers = new Headers(request.headers);
    headers.set("x-nonce", nonce);
    headers.set("Content-Security-Policy", policy);

    const response = NextResponse.next({ request: { headers } });
    response.headers.set("Content-Security-Policy", policy);

    return response;
}

export const config = {
    // Only pages need this. The backend sets its own policy for the API.
    matcher: ["/((?!api/|_next/static|_next/image).*)"],
};
