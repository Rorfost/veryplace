import { NextRequest } from "next/server";
import { afterEach, expect, test, vi } from "vitest";
import { config, proxy } from "./proxy";

afterEach(() => {
    vi.unstubAllEnvs();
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
            headers: { "x-page": "https://another.example" },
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
