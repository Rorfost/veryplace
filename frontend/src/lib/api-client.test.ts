import { beforeEach, describe, expect, test, vi } from "vitest";
import { fakeUploads } from "@/test/fake-uploads";
import { api as realApi, ApiError } from "./api-client";

// Most tests only check how a request is sent, so they use invented addresses.
const api = realApi as unknown as Record<
    keyof typeof realApi,
    (path: string, ...rest: unknown[]) => Promise<unknown>
>;

const fetchMock = vi.fn<typeof fetch>();

function json(status: number, body: unknown, headers?: HeadersInit) {
    return new Response(JSON.stringify(body), { status, headers });
}

function setCsrfCookie(value: string) {
    document.cookie = `XSRF-TOKEN=${value}; path=/`;
}

function removeCsrfCookie() {
    document.cookie = "XSRF-TOKEN=; path=/; max-age=0";
}

/** The requests that were sent, such as "POST /api/v1/notes". */
function sentRequests() {
    return fetchMock.mock.calls.map(
        ([address, options]) => `${options?.method} ${address}`,
    );
}

function sentHeaders(call = 0) {
    return new Headers(fetchMock.mock.calls[call][1]?.headers);
}

async function errorOf(request: Promise<unknown>): Promise<ApiError> {
    const error = await request.catch((reason: unknown) => reason);
    expect(error).toBeInstanceOf(ApiError);

    return error as ApiError;
}

beforeEach(() => {
    fetchMock.mockReset();
    vi.stubGlobal("fetch", fetchMock);
    setCsrfCookie("token-1");
});

describe("a request that works", () => {
    test("reads data from the API", async () => {
        fetchMock.mockResolvedValue(json(200, { title: "Milk" }));

        await expect(api.get("/notes/1")).resolves.toEqual({ title: "Milk" });
        expect(sentRequests()).toEqual(["GET /api/v1/notes/1"]);
    });

    test("adds the question to the address, without its empty parts", async () => {
        fetchMock.mockResolvedValue(json(200, []));

        await api.get("/notes", {
            query: { text: "milk & tea", folder: undefined, tag: "a" },
        });

        expect(sentRequests()).toEqual([
            "GET /api/v1/notes?text=milk+%26+tea&tag=a",
        ]);
    });

    test("sends data as JSON", async () => {
        fetchMock.mockResolvedValue(json(201, { id: "1" }));

        await api.post("/notes", { title: "Milk" });

        expect(sentRequests()).toEqual(["POST /api/v1/notes"]);
        expect(sentHeaders().get("Content-Type")).toBe("application/json");
        expect(fetchMock.mock.calls[0][1]?.body).toBe('{"title":"Milk"}');
    });

    test.each([202, 204])("accepts an empty answer (%i)", async (status) => {
        fetchMock.mockResolvedValue(new Response(null, { status }));

        await expect(api.delete("/notes/1")).resolves.toBeUndefined();
    });
});

// "pnpm build" and "pnpm typecheck" check these. They fail when a wrong call is accepted.
describe("the types from the API contract", () => {
    const email = "asha@example.com";
    const password = "quiet harbor";

    test("accept the right addresses and fields", async () => {
        fetchMock.mockImplementation(
            async () => new Response(null, { status: 204 }),
        );

        await realApi.post("/auth/login", { email, password });
        await realApi.post("/auth/logout");
        await realApi.get("/csrf-token");
        await realApi.get("/username-availability", {
            query: { username: "raj" },
        });

        expect(sentRequests()).toEqual([
            "POST /api/v1/auth/login",
            "POST /api/v1/auth/logout",
            "GET /api/v1/csrf-token",
            "GET /api/v1/username-availability?username=raj",
        ]);
    });

    test("refuse everything else", () => {
        const wrongCalls = () => [
            // @ts-expect-error This address does not exist.
            realApi.post("/auth/log-in", { email, password }),
            // @ts-expect-error The method is wrong.
            realApi.get("/auth/login"),
            // @ts-expect-error The password is missing.
            realApi.post("/auth/login", { email }),
            // @ts-expect-error The body is missing.
            realApi.post("/auth/login"),
            // @ts-expect-error The type is wrong.
            realApi.post("/auth/login", { email, password, keepLoggedIn: 1 }),
            // @ts-expect-error The field has another name.
            realApi.post("/auth/login", { email, password, stay: true }),
            // @ts-expect-error The browser opens this one as a page.
            realApi.get("/auth/google"),
            // @ts-expect-error The username is missing.
            realApi.get("/username-availability"),
            // @ts-expect-error The question has another name.
            realApi.get("/username-availability", { query: { name: "raj" } }),
            // @ts-expect-error This address has no question.
            realApi.get("/csrf-token", { query: { username: "raj" } }),
        ];

        // @ts-expect-error No error has this code.
        const wrongCode = (error: ApiError) => error.code === "WRONG_LOGN";

        // Only the types matter here, so nothing is sent.
        expect([wrongCalls, wrongCode]).toHaveLength(2);
        expect(sentRequests()).toEqual([]);
    });
});

describe("the CSRF token", () => {
    test.each([
        ["POST", () => api.post("/notes", {})],
        ["PATCH", () => api.patch("/notes/1", {})],
        ["DELETE", () => api.delete("/notes/1")],
    ])("goes back with every change (%s)", async (_, change) => {
        fetchMock.mockResolvedValue(new Response(null, { status: 204 }));

        await change();

        expect(sentHeaders().get("X-XSRF-TOKEN")).toBe("token-1");
    });

    test("is not sent when we only read", async () => {
        fetchMock.mockResolvedValue(json(200, {}));

        await api.get("/notes");

        expect(sentHeaders().has("X-XSRF-TOKEN")).toBe(false);
    });

    test("is asked for once when it is missing, also for two changes at the same time", async () => {
        removeCsrfCookie();

        fetchMock.mockImplementation(async (address) => {
            if (address === "/api/v1/csrf-token") {
                // The cookie arrives later, so the second change starts without it.
                await Promise.resolve();
                setCsrfCookie("token-2");
            }

            return new Response(null, { status: 204 });
        });

        await Promise.all([api.post("/notes", {}), api.post("/tasks", {})]);

        const [first, ...changes] = sentRequests();

        expect(first).toBe("GET /api/v1/csrf-token");
        expect(changes.sort()).toEqual([
            "POST /api/v1/notes",
            "POST /api/v1/tasks",
        ]);
        expect(sentHeaders(1).get("X-XSRF-TOKEN")).toBe("token-2");
        expect(sentHeaders(2).get("X-XSRF-TOKEN")).toBe("token-2");
    });

    test("is asked for again after a try that failed", async () => {
        removeCsrfCookie();
        fetchMock.mockRejectedValueOnce(new TypeError("Failed to fetch"));

        await errorOf(api.post("/notes", {}));

        fetchMock.mockImplementation(async () => {
            setCsrfCookie("token-3");

            return new Response(null, { status: 204 });
        });

        fetchMock.mockClear();
        await api.post("/notes", {});

        expect(sentRequests()).toEqual([
            "GET /api/v1/csrf-token",
            "POST /api/v1/notes",
        ]);
        expect(sentHeaders(1).get("X-XSRF-TOKEN")).toBe("token-3");
    });
});

describe("a request that fails", () => {
    test("gives the message, the code and the wrong fields", async () => {
        fetchMock.mockResolvedValue(
            json(400, {
                detail: "Some fields are not correct.",
                code: "VALIDATION_FAILED",
                errors: [{ field: "title", message: "must not be blank" }],
            }),
        );

        const error = await errorOf(api.post("/notes", {}));

        expect(error.message).toBe("Some fields are not correct.");
        expect(error.status).toBe(400);
        expect(error.code).toBe("VALIDATION_FAILED");
        expect(error.fieldErrors).toEqual([
            { field: "title", message: "must not be blank" },
        ]);
    });

    test.each([
        { seconds: "1", wait: "1 minute" },
        { seconds: "60", wait: "1 minute" },
        { seconds: "61", wait: "2 minutes" },
        { seconds: "900", wait: "15 minutes" },
    ])("tells how long to wait: $seconds s", async ({ seconds, wait }) => {
        fetchMock.mockResolvedValue(
            json(
                429,
                { detail: "Too many tries.", code: "TOO_MANY_REQUESTS" },
                { "Retry-After": seconds },
            ),
        );

        const error = await errorOf(api.post("/auth/signup", {}));

        expect(error.retryAfterSeconds).toBe(Number(seconds));
        expect(error.message).toBe(`Too many tries. Try again in ${wait}.`);
    });

    test("without a time to wait, the message of the backend stays", async () => {
        fetchMock.mockResolvedValue(
            json(429, { detail: "Wait a bit.", code: "TOO_MANY_REQUESTS" }),
        );

        const error = await errorOf(api.post("/auth/signup", {}));

        expect(error.message).toBe("Wait a bit.");
    });

    test("gives the ID of a mistake on our side", async () => {
        fetchMock.mockResolvedValue(
            json(500, {
                detail: "Something went wrong.",
                code: "INTERNAL_SERVER_ERROR",
                errorId: "abc",
            }),
        );

        expect((await errorOf(api.get("/notes"))).errorId).toBe("abc");
    });

    // The frontend answers with plain text when it cannot reach the backend.
    test.each([
        ["plain text", "Internal Server Error", 500],
        ["a web page", "<html></html>", 502],
        ["JSON that is not our error format", '"broken"', 503],
        ["a broken answer to a request that worked", "<html></html>", 200],
    ])("explains %s", async (_, body, status) => {
        fetchMock.mockResolvedValue(new Response(body, { status }));

        const error = await errorOf(api.get("/notes"));

        expect(error.code).toBe("SERVER_UNAVAILABLE");
        expect(error.message).toBe(
            "VeryPlace is not available right now. Try again in a few minutes.",
        );
    });

    test("explains a missing connection", async () => {
        fetchMock.mockRejectedValue(new TypeError("Failed to fetch"));

        const error = await errorOf(api.get("/notes"));

        expect(error.code).toBe("NO_CONNECTION");
        expect(error.message).toBe(
            "We could not reach VeryPlace. Check your internet connection and try again.",
        );
    });

    test("a cancelled request is not shown as a missing connection", async () => {
        const cancelled = new DOMException("Cancelled", "AbortError");
        fetchMock.mockRejectedValue(cancelled);

        const controller = new AbortController();
        const request = api.get("/notes", { signal: controller.signal });

        await expect(request).rejects.toBe(cancelled);
        expect(fetchMock.mock.calls[0][1]?.signal).toBe(controller.signal);
    });
});

describe("a file that the page changes first", () => {
    test("comes as it is", async () => {
        fetchMock.mockResolvedValue(new Response("picture"));

        const file = await realApi.getFile("/accounts/me/google-photo");

        expect(await file.text()).toBe("picture");
    });

    test("explains a problem like every other request", async () => {
        fetchMock.mockResolvedValue(
            Response.json(
                { code: "GOOGLE_PHOTO_NOT_FOUND", detail: "No photo." },
                { status: 404 },
            ),
        );

        await expect(
            realApi.getFile("/accounts/me/google-photo"),
        ).rejects.toMatchObject({
            code: "GOOGLE_PHOTO_NOT_FOUND",
            message: "No photo.",
        });
    });
});

describe("an upload", () => {
    const file = new File(["hello"], "a.txt");

    function start(signal = new AbortController().signal) {
        const uploads = fakeUploads();
        const onProgress = vi.fn();
        const saved = realApi.upload("/files", file, { signal, onProgress });

        return { uploads, onProgress, saved };
    }

    test("sends the file with the token and says how much is done", async () => {
        const { uploads, onProgress, saved } = start();
        await vi.waitFor(() => expect(uploads).toHaveLength(1));

        expect(uploads[0]).toMatchObject({
            address: "POST /api/v1/files",
            headers: { "X-XSRF-TOKEN": "token", Accept: "application/json" },
        });
        expect(uploads[0].file.name).toBe("a.txt");

        uploads[0].send(0.25);
        expect(onProgress).toHaveBeenCalledExactlyOnceWith(0.25);

        await uploads[0].answer(201, { id: "1" });
        await expect(saved).resolves.toEqual({ id: "1" });
    });

    test("can have an answer without content", async () => {
        const { uploads, saved } = start();
        await vi.waitFor(() => expect(uploads).toHaveLength(1));

        await uploads[0].answer(204, undefined);
        await expect(saved).resolves.toBeUndefined();
    });

    test("has the same errors as every other request", async () => {
        const { uploads, saved } = start();
        const error = errorOf(saved);
        await vi.waitFor(() => expect(uploads).toHaveLength(1));

        await uploads[0].answer(
            429,
            { code: "TOO_MANY_REQUESTS", detail: "Too many." },
            { "Retry-After": "61" },
        );

        expect(await error).toMatchObject({
            status: 429,
            code: "TOO_MANY_REQUESTS",
            message: "Too many tries. Try again in 2 minutes.",
        });
    });

    test("says when there is no connection", async () => {
        const { uploads, saved } = start();
        const error = errorOf(saved);
        await vi.waitFor(() => expect(uploads).toHaveLength(1));

        await uploads[0].loseConnection();

        expect(await error).toMatchObject({ status: 0, code: "NO_CONNECTION" });
    });

    test("stops when somebody cancels it", async () => {
        const controller = new AbortController();
        const { uploads, saved } = start(controller.signal);
        const result = saved.catch((reason: unknown) => reason);
        await vi.waitFor(() => expect(uploads).toHaveLength(1));

        controller.abort();

        expect(await result).toBe(controller.signal.reason);
        expect(uploads[0].wasCancelled).toBe(true);
    });

    test("does not start when it was cancelled before", async () => {
        const { uploads, saved } = start(AbortSignal.abort());

        await expect(saved).rejects.toThrow();
        expect(uploads).toHaveLength(0);
    });
});
