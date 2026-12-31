import type { NextConfig } from "next";
import packageFile from "./package.json";

const securityHeaders = [
    // The browser must trust our file types and not guess them.
    { key: "X-Content-Type-Options", value: "nosniff" },
    // Other websites must not see the full address of a private page or shared link.
    { key: "Referrer-Policy", value: "strict-origin-when-cross-origin" },
    // Other websites must not show our pages inside a frame.
    { key: "X-Frame-Options", value: "DENY" },
];

// Fixed when the app is built. See "Settings" in docs/SETUP.md.
const backendAddress = () =>
    process.env.BACKEND_ADDRESS ?? "http://localhost:8080";

// The real site must not go online while one of these is missing. The law asks who runs a website.
const neededOnTheRealSite = [
    "BACKEND_ADDRESS",
    "FRONTEND_SECRET",
    "OPERATOR_NAME",
    "OPERATOR_COUNTRY",
    "CONTACT_EMAIL",
];

if (process.env.VERCEL_ENV === "production") {
    const missing = neededOnTheRealSite.filter((name) => !process.env[name]);

    if (missing.length > 0) {
        throw new Error(
            `Set these in Vercel first (see frontend/.env.example): ${missing.join(", ")}`,
        );
    }
}

/** The host tells which commit it builds. On your own computer, there is only the number. */
const appVersion = [
    packageFile.version,
    process.env.VERCEL_GIT_COMMIT_SHA?.slice(0, 7),
]
    .filter(Boolean)
    .join("-");

const nextConfig: NextConfig = {
    // The build writes these into the code. See "login-state.ts" and "about-section.tsx".
    env: { BACKEND_ADDRESS: backendAddress(), APP_VERSION: appVersion },
    // Creates a small self-contained server for the Docker image.
    output: "standalone",
    // The rules for this repo are in the root AGENTS.md, so "next dev" must not create another one.
    agentRules: false,
    experimental: {
        agentUpgrade: false,
        // For uploads. A file can have 20 MB, and the form around it needs a little more. Without this,
        // Next.js cuts a request after 10 MB. The backend has the same limit in application.yaml.
        proxyClientMaxBodySize: "21mb",
        // In milliseconds. The backend answers an upload when the storage has the whole file, and that
        // can take up to 2 minutes when it must try again.
        proxyTimeout: 150_000,
    },
    poweredByHeader: false,
    // While we develop. On the left, the badge of Next.js would lie on the user menu of the app.
    devIndicators: { position: "bottom-right" },
    headers: async () => [{ source: "/:path*", headers: securityHeaders }],
    // The browser talks only to this app, and this app passes API requests on to the backend. Our
    // secure cookies need one address for both.
    rewrites: async () => [
        {
            source: "/api/:path*",
            destination: `${backendAddress()}/api/:path*`,
        },
    ],
    cacheComponents: true,
    partialPrefetching: true,
    turbopack: {
        rules: {
            "*.css": {
                loaders: ["@tailwindcss/turbopack"],
                as: "*.css",
            },
        },
    },
};

export default nextConfig;
