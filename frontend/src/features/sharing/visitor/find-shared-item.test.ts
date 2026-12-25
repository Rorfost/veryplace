import { NextRequest } from "next/server";
import { beforeEach, expect, test, vi } from "vitest";
import { findSharedItem } from "./find-shared-item";

const WEBSITE = "https://example.com/goa-trip?day=2";

function backendAnswers(answer: () => Response | Promise<Response>) {
    const send = vi.fn<typeof fetch>(async () => answer());
    vi.stubGlobal("fetch", send);

    return send;
}

function open(page: string, headers?: HeadersInit) {
    return findSharedItem(
        new NextRequest(`https://veryplace.example${page}`, { headers }),
    );
}

beforeEach(() => vi.stubEnv("BACKEND_ADDRESS", "http://localhost:8080"));

test("asks the backend about the link", async () => {
    const answer = {
        needsPassword: false,
        hasOpenLimit: false,
        targetUrl: WEBSITE,
    };
    const send = backendAnswers(() => Response.json(answer));

    expect(await open("/s/k7m2xq9r?from=chat")).toEqual(answer);
    expect(await open("/s/raj/my-trip")).toEqual(answer);

    expect(send.mock.calls.map(([address]) => address)).toEqual([
        "http://localhost:8080/api/v1/shared-items/k7m2xq9r",
        "http://localhost:8080/api/v1/shared-items/raj/my-trip",
    ]);
});

test("passes on the address of the visitor, and no cookies", async () => {
    const send = backendAnswers(() => Response.json({}));

    await open("/s/k7m2xq9r", {
        "X-Forwarded-For": "203.0.113.5",
        Cookie: "__Host-session=abc",
    });

    const options = send.mock.calls[0][1];
    expect([...new Headers(options?.headers)]).toEqual([
        ["x-forwarded-for", "203.0.113.5"],
    ]);
    expect(options?.cache).toBe("no-store");
});

test("other pages have nothing to do with it", async () => {
    const send = backendAnswers(() => Response.json({}));

    expect(await open("/settings")).toBeUndefined();
    expect(send).not.toHaveBeenCalled();
});

test("knows by itself that an address cannot exist", async () => {
    const send = backendAnswers(() => Response.json({}));

    expect(await open("/s/raj/my-trip/more")).toEqual({
        problem: "SHARED_ITEM_NOT_FOUND",
    });
    expect(send).not.toHaveBeenCalled();
});

test("says why a link does not open", async () => {
    backendAnswers(() =>
        Response.json(
            { code: "SHARED_ITEM_EXPIRED", detail: "This link has expired." },
            { status: 410 },
        ),
    );

    expect(await open("/s/k7m2xq9r")).toEqual({
        problem: "SHARED_ITEM_EXPIRED",
    });
});

test.each([
    ["a proxy answers", () => new Response("Bad gateway", { status: 502 })],
    ["the answer has no code", () => Response.json({}, { status: 500 })],
    ["nobody answers", () => Promise.reject(new TypeError("fetch failed"))],
])("the page can still say something when %s", async (_name, answer) => {
    backendAnswers(answer);

    expect(await open("/s/k7m2xq9r")).toEqual({
        problem: "SERVER_UNAVAILABLE",
    });
});
