import { NextRequest } from "next/server";
import { afterEach, expect, test, vi } from "vitest";
import { readFoundItem } from "@/features/sharing/visitor/find-shared-item";
import { asha } from "@/test/asha";
import { config, proxy } from "./proxy";

afterEach(() => {
    vi.unstubAllEnvs();
    vi.unstubAllGlobals();
});

function openPage(headers?: HeadersInit) {
    return proxy(new NextRequest("https://veryplace.example/", { headers }));
}

function policyOf(response: Response) {
    const policy = response.headers.get("Content-Security-Policy") ?? "";

    return new Map(
        policy.split("; ").map((rule) => {
            const [name, ...sources] = rule.split(" ");

            return [name, sources];
        }),
    );
}

/** Next.js sends changed request headers to the page under this name. */
function headerForThePage(response: Response, name: string) {
    return response.headers.get(`x-middleware-request-${name}`);
}

test("runs only scripts with the code of this visit", async () => {
    vi.stubEnv("NODE_ENV", "production");

    const scripts = policyOf(await openPage()).get("script-src");

    expect(scripts).toEqual([
        "'self'",
        expect.stringMatching(/^'nonce-[\w+/=]{22,}'$/),
        "'strict-dynamic'",
    ]);
});

test("uses a new code for every visit", async () => {
    const first = policyOf(await openPage()).get("script-src");
    const second = policyOf(await openPage()).get("script-src");

    expect(first).not.toEqual(second);
});

test("gives the page the same code, also when the visitor sends another one", async () => {
    const response = await openPage({
        "x-nonce": "from-the-visitor",
        "Content-Security-Policy": "script-src 'nonce-from-the-visitor'",
    });

    const nonce = headerForThePage(response, "x-nonce");

    expect(nonce).not.toBe("from-the-visitor");
    expect(policyOf(response).get("script-src")).toContain(`'nonce-${nonce}'`);
    expect(headerForThePage(response, "content-security-policy")).toBe(
        response.headers.get("Content-Security-Policy"),
    );
});

test("allows nothing from other websites", async () => {
    vi.stubEnv("NODE_ENV", "production");

    const policy = policyOf(await openPage());

    expect(policy.get("default-src")).toEqual(["'self'"]);
    // A picture that the user has just chosen is a "blob:".
    expect(policy.get("img-src")).toEqual(["'self'", "blob:"]);
    expect(policy.get("object-src")).toEqual(["'none'"]);
    expect(policy.get("base-uri")).toEqual(["'none'"]);
    expect(policy.get("form-action")).toEqual(["'self'"]);
    expect(policy.get("frame-ancestors")).toEqual(["'none'"]);
    expect([...policy.values()].flat().join(" ")).not.toMatch(/https?:|\*/);
});

test("allows eval only while developing, because React needs it there", async () => {
    vi.stubEnv("NODE_ENV", "development");
    expect(policyOf(await openPage()).get("script-src")).toContain(
        "'unsafe-eval'",
    );

    vi.stubEnv("NODE_ENV", "production");
    expect(policyOf(await openPage()).get("script-src")).not.toContain(
        "'unsafe-eval'",
    );
});

test.each([
    ["/", true],
    ["/login", true],
    ["/apiary", true],
    ["/api/v1/notes", false],
    ["/_next/static/chunks/a.js", false],
])("runs for pages but not for the API or files (%s)", (path, runs) => {
    expect(new RegExp(`^${config.matcher[0]}$`).test(path)).toBe(runs);
});

test("tells a private page its own address, also when the visitor sends another one", async () => {
    const response = await proxy(
        new NextRequest("https://veryplace.example/notes?tag=a%26b", {
            headers: {
                "x-page": "https://another.example",
                cookie: "__Host-session=abc",
            },
        }),
    );

    expect(headerForThePage(response, "x-page")).toBe("/notes?tag=a%26b");
});

test("a visitor who opens a private page gets a real redirect", async () => {
    const response = await proxy(
        new NextRequest("https://veryplace.example/dashboard?tag=a"),
    );

    expect(response.status).toBe(307);
    expect(response.headers.get("Location")).toBe(
        "https://veryplace.example/login?next=%2Fdashboard%3Ftag%3Da",
    );
});

/* ---- Shared links ---- */

const WEBSITE = "https://example.com/goa-trip?day=2";

const foundItemForThePage = (response: Response) =>
    readFoundItem(headerForThePage(response, "x-shared-item") ?? "");

function openSharedLink(answer: unknown, status = 200, headers?: HeadersInit) {
    vi.stubGlobal("fetch", async () => Response.json(answer, { status }));

    return proxy(
        new NextRequest("https://veryplace.example/s/k7m2xq9r", { headers }),
    );
}

test("a simple shared link goes to the website at once", async () => {
    const response = await openSharedLink({
        kind: "LINK",
        needsPassword: false,
        hasOpenLimit: false,
        website: null,
        targetUrl: WEBSITE,
    });

    // The browser must ask us every time, because the owner or VeryPlace can turn the link off.
    expect(response.status).toBe(307);
    expect(response.headers.get("Cache-Control")).toBe("no-store");
    expect(response.headers.get("Location")).toBe(WEBSITE);
});

test("tells the page what the visitor needs, also when the visitor sends something else", async () => {
    const item = {
        kind: "LINK",
        needsPassword: true,
        hasOpenLimit: false,
        website: null,
        targetUrl: null,
        // A header cannot hold these letters as they are.
        file: { name: "यात्रा 🌴 100%.pdf", sizeBytes: 5 },
    };
    const response = await openSharedLink(item, 200, {
        "x-shared-item": '{"needsPassword":false}',
    });

    expect(response.headers.get("Location")).toBeNull();
    expect(foundItemForThePage(response)).toEqual(item);
    expect(policyOf(response).get("script-src")).toContain(
        `'nonce-${headerForThePage(response, "x-nonce")}'`,
    );
});

test("tells the page why a link is closed", async () => {
    const response = await openSharedLink(
        { code: "SHARED_ITEM_EXPIRED", detail: "This link has expired." },
        410,
    );

    expect(foundItemForThePage(response)).toEqual({
        problem: "SHARED_ITEM_EXPIRED",
    });
});

test("a link that does not exist gets the page for unknown addresses", async () => {
    const response = await openSharedLink(
        { code: "SHARED_ITEM_NOT_FOUND", detail: "This link does not exist." },
        404,
    );

    // No page has this address, so Next.js answers with the status 404.
    expect(response.headers.get("x-middleware-rewrite")).toBe(
        "https://veryplace.example/s",
    );
    expect(headerForThePage(response, "x-nonce")).not.toBeNull();
});

test.each(["prefetch", "prefetch;prerender"])(
    "a browser that loads a shared link before the click must ask again (%s)",
    async (purpose) => {
        const backend = vi.fn();
        vi.stubGlobal("fetch", backend);

        const response = await proxy(
            new NextRequest("https://veryplace.example/s/k7m2xq9r", {
                headers: { "Sec-Purpose": purpose },
            }),
        );

        expect(response.status).toBe(503);
        expect(response.headers.get("Cache-Control")).toBe("no-store");
        expect(backend).not.toHaveBeenCalled();
    },
);

test("a public profile that does not exist, or is off, gets the page for unknown addresses", async () => {
    vi.stubGlobal("fetch", async () => new Response(null, { status: 404 }));

    const response = await proxy(
        new NextRequest("https://veryplace.example/u/nobody"),
    );

    expect(response.headers.get("x-middleware-rewrite")).toBe(
        "https://veryplace.example/s",
    );
});

test.each([
    ["the owner", asha.username, "https://veryplace.example/profile"],
    ["somebody else", "other_user", null],
])(
    "a private profile leads %s to the right page",
    async (_who, username, page) => {
        vi.stubGlobal("fetch", async (address: string) =>
            address.endsWith("/accounts/me")
                ? Response.json({ ...asha, username })
                : new Response(null, { status: 404 }),
        );

        const response = await proxy(
            new NextRequest(`https://veryplace.example/u/${asha.username}`, {
                headers: { Cookie: "__Host-session=abc" },
            }),
        );

        expect(response.headers.get("Location")).toBe(page);
    },
);

test("an old username leads to the page with the new one", async () => {
    vi.stubGlobal("fetch", async () => Response.json({ username: "raj_new" }));

    const response = await proxy(
        new NextRequest("https://veryplace.example/u/raj"),
    );

    expect(response.headers.get("Location")).toBe(
        "https://veryplace.example/u/raj_new",
    );
});

test("a browser may load our other pages before the click", async () => {
    const response = await openPage({ "Sec-Purpose": "prefetch" });

    expect(response.status).toBe(200);
});

/* ---- The admin area ---- */

function openAdminArea(answer?: Response) {
    vi.stubGlobal("fetch", async () => answer);

    return proxy(
        new NextRequest("https://veryplace.example/admin/users", {
            headers: answer ? { cookie: "__Host-session=abc" } : {},
        }),
    );
}

const isMissing = (response: Response) =>
    response.headers.has("x-middleware-rewrite");

test("for everybody else, the admin area is an address that does not exist", async () => {
    const forVisitor = await openAdminArea();
    const withOldLogin = await openAdminArea(
        new Response(null, { status: 401 }),
    );
    const forUser = await openAdminArea(Response.json(asha));

    [forVisitor, withOldLogin, forUser].forEach((response) =>
        expect(isMissing(response)).toBe(true),
    );
});

test("the admin area opens for the admin, and without an answer of the backend", async () => {
    const forAdmin = await openAdminArea(
        Response.json({ ...asha, isAdmin: true }),
    );
    const withoutBackend = await openAdminArea(
        new Response(null, { status: 503 }),
    );

    expect(isMissing(forAdmin)).toBe(false);
    expect(isMissing(withoutBackend)).toBe(false);
});
