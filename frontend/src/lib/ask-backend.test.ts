import { beforeEach, expect, test, vi } from "vitest";
import vercel from "../../vercel.json";
import { askBackend, SECRET_HEADER } from "./ask-backend";

const send = vi.fn<typeof fetch>(async () => Response.json({}));

function sentHeaders() {
    return Object.fromEntries(new Headers(send.mock.calls[0][1]?.headers));
}

beforeEach(() => {
    send.mockClear();
    vi.stubGlobal("fetch", send);
    vi.stubEnv("BACKEND_ADDRESS", "https://backend.example");
});

test("asks our backend, and saves nothing", async () => {
    await askBackend("/accounts/me", {
        longestWait: 1000,
        headers: { Cookie: "a=b" },
    });

    expect(send.mock.calls[0][0]).toBe(
        "https://backend.example/api/v1/accounts/me",
    );
    expect(send.mock.calls[0][1]?.cache).toBe("no-store");
    expect(sentHeaders()).toEqual({ cookie: "a=b" });
});

test("proves with the secret that the question comes from our website", async () => {
    vi.stubEnv("FRONTEND_SECRET", "our-secret");

    await askBackend("/guest-sharing", { longestWait: 1000 });

    expect(sentHeaders()).toEqual({ "x-frontend-secret": "our-secret" });
});

test("on Vercel, the requests of the browser get the same secret", () => {
    const [route] = vercel.routes;

    expect("/api/v1/notes".replace(new RegExp(`^${route.src}$`), "$1")).toBe(
        "v1/notes",
    );
    expect(route.dest).toBe("$BACKEND_ADDRESS/api/$1");
    expect(route.env).toEqual(["BACKEND_ADDRESS"]);
    expect(route.transforms).toEqual([
        {
            type: "request.headers",
            op: "set",
            target: { key: SECRET_HEADER.toLowerCase() },
            args: "$FRONTEND_SECRET",
            env: ["FRONTEND_SECRET"],
        },
    ]);
});
