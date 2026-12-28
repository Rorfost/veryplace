import { beforeEach, expect, test, vi } from "vitest";
import { usualAccount } from "@/test/asha";
import { getLoginState } from "./login-state";

const cookieJar = new Map<string, string>();

vi.mock("next/headers", () => ({
    cookies: async () => ({
        get: (name: string) =>
            cookieJar.has(name)
                ? { name, value: cookieJar.get(name) }
                : undefined,
    }),
}));

const account = {
    id: "1",
    name: "Asha",
    email: "asha@example.com",
    username: "asha",
    hasPassword: true,
    ...usualAccount,
};

function backendAnswers(answer: () => Response | Promise<Response>) {
    const send = vi.fn<typeof fetch>(async () => answer());
    vi.stubGlobal("fetch", send);

    return send;
}

beforeEach(() => {
    vi.stubEnv("BACKEND_ADDRESS", "http://localhost:8080");
    cookieJar.clear();
    cookieJar.set("__Host-session", "abc");
});

test("finds the user, and gives the backend only the login cookie", async () => {
    cookieJar.set("theme", "dark");
    const send = backendAnswers(() => Response.json(account));

    expect(await getLoginState()).toEqual({ status: "logged in", account });

    const [address, options] = send.mock.calls[0];
    expect(address).toBe("http://localhost:8080/api/v1/accounts/me");
    expect(Object.fromEntries(new Headers(options?.headers))).toEqual({
        cookie: "__Host-session=abc",
    });
    expect(options?.cache).toBe("no-store");
});

test("asks nobody when there is no login cookie", async () => {
    cookieJar.clear();
    const send = backendAnswers(() => Response.json(account));

    expect(await getLoginState()).toEqual({ status: "logged out" });
    expect(send).not.toHaveBeenCalled();
});

test("knows that a login has ended", async () => {
    backendAnswers(() => Response.json({}, { status: 401 }));

    expect(await getLoginState()).toEqual({ status: "logged out" });
});

test.each([
    ["it has an error", () => Response.json({ code: "X" }, { status: 500 })],
    ["a proxy answers", () => new Response("<h1>Bad gateway</h1>")],
    ["nobody answers", () => Promise.reject(new TypeError("fetch failed"))],
])("does not call it a logout when %s", async (_name, answer) => {
    backendAnswers(answer);

    expect(await getLoginState()).toEqual({ status: "unknown" });
});

test("does not wait longer than five seconds", async () => {
    const timeLimit = vi
        .spyOn(AbortSignal, "timeout")
        .mockReturnValue(AbortSignal.abort());

    vi.stubGlobal("fetch", async (_address: string, options: RequestInit) => {
        options.signal?.throwIfAborted();

        return Response.json(account);
    });

    expect(await getLoginState()).toEqual({ status: "unknown" });
    expect(timeLimit).toHaveBeenCalledWith(5000);
});
