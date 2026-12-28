import { onlineManager, QueryObserver } from "@tanstack/react-query";
import { afterEach, beforeEach, expect, test, vi } from "vitest";
import { ApiError } from "./api-client";
import { createQueryClient } from "./query-client";

beforeEach(() => {
    vi.useFakeTimers();
});

afterEach(() => {
    vi.useRealTimers();
});

function apiError(status: number) {
    return new ApiError("Failed", { status, code: "INTERNAL_SERVER_ERROR" });
}

async function countReads(error: Error) {
    const queryFn = vi.fn().mockRejectedValue(error);

    const query = createQueryClient()
        .fetchQuery({
            queryKey: ["notes"],
            queryFn,
            // fetchQuery turns retries off, so use the rule of our client.
            retry: createQueryClient().getDefaultOptions().queries?.retry,
        })
        .catch(() => {});

    await vi.runAllTimersAsync();
    await query;

    return queryFn.mock.calls.length;
}

test.each([0, 500, 503])(
    "tries to read two more times when the problem may go away (%i)",
    async (status) => {
        expect(await countReads(apiError(status))).toBe(3);
    },
);

test.each([400, 401, 403, 404, 429])(
    "does not try again when the answer would be the same (%i)",
    async (status) => {
        expect(await countReads(apiError(status))).toBe(1);
    },
);

test("does not repeat a mistake in our own code", async () => {
    expect(await countReads(new Error("bug"))).toBe(1);
});

test("never sends a change twice", async () => {
    const mutationFn = vi.fn().mockRejectedValue(apiError(500));
    const client = createQueryClient();

    const change = client
        .getMutationCache()
        .build(client, { mutationFn })
        .execute(undefined)
        .catch(() => {});

    await vi.runAllTimersAsync();
    await change;

    expect(mutationFn).toHaveBeenCalledTimes(1);
});

test("shows an error without internet instead of waiting without an end", async () => {
    onlineManager.setOnline(false);

    const observer = new QueryObserver(createQueryClient(), {
        queryKey: ["notes"],
        queryFn: () => Promise.reject(apiError(0)),
    });

    const stop = observer.subscribe(() => {});
    await vi.runAllTimersAsync();

    expect(observer.getCurrentResult().status).toBe("error");

    stop();
    onlineManager.setOnline(true);
});
