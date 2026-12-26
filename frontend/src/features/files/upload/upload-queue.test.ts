import { expect, test, vi } from "vitest";
import {
    ApiError,
    type ApiErrorCode,
    type UploadOptions,
} from "@/lib/api-client";
import { createUploadQueue } from "./upload-queue";

const file = (name: string) => new File(["hello"], name);
const chosen = (...names: string[]) =>
    names.map((name) => ({ file: file(name) }));

const problem = (status: number, code: ApiErrorCode) =>
    new ApiError(`Problem ${code}`, { status, code });

/** A queue whose uploads wait until the test ends them. */
function openQueue() {
    const running: (UploadOptions & {
        name: string;
        save: () => void;
        fail: (error: unknown) => void;
    })[] = [];
    const calls = { onSaved: vi.fn(), onError: vi.fn(), onEnd: vi.fn() };

    const queue = createUploadQueue({
        ...calls,
        send: ({ name }, options) =>
            new Promise<void>((save, fail) => {
                running.push({ ...options, name, save, fail });
                options.signal.addEventListener("abort", () =>
                    fail(options.signal.reason),
                );
            }),
    });

    /** Lets the queue notice what happened. */
    const settle = () => new Promise((resolve) => setTimeout(resolve));

    return { queue, running, settle, ...calls };
}

const namesOf = (files: { name: string }[]) => files.map(({ name }) => name);

test("uploads one file after the other", async () => {
    const { queue, running, settle, onSaved, onEnd } = openQueue();

    queue.add(chosen("a.txt", "b.txt"));

    expect(namesOf(running)).toEqual(["a.txt"]);
    expect(queue.getState()).toMatchObject({ finished: 0, failed: [] });
    expect(namesOf(queue.getState().waiting)).toEqual(["b.txt"]);

    running[0].onProgress(0.5);
    expect(queue.getState().current?.percent).toBe(50);

    running[0].save();
    await settle();

    expect(namesOf(running)).toEqual(["a.txt", "b.txt"]);
    expect(queue.getState()).toMatchObject({
        current: { percent: 0 },
        finished: 1,
    });
    expect(onSaved).toHaveBeenCalledOnce();
    expect(onEnd).not.toHaveBeenCalled();

    // The user can add more while one is on its way.
    queue.add(chosen("c.txt"));
    running[1].save();
    await settle();
    running[2].save();
    await settle();

    expect(queue.getState()).toEqual({
        current: null,
        waiting: [],
        finished: 0,
        failed: [],
    });
    expect(onEnd).toHaveBeenCalledExactlyOnceWith({ saved: 3, failed: 0 });
});

test("a wrong file does not stop the next one", async () => {
    const { queue, running, settle, onEnd } = openQueue();
    queue.add([
        { file: file("empty.txt"), problem: "This file is empty." },
        ...chosen("page.html", "b.txt"),
    ]);

    running[0].fail(problem(400, "WEB_PAGE_NOT_ALLOWED"));
    await settle();
    running[1].save();
    await settle();

    expect(
        queue.getState().failed.map(({ file: { name }, ...rest }) => ({
            name,
            ...rest,
        })),
    ).toEqual([
        {
            name: "empty.txt",
            problem: "This file is empty.",
            canTryAgain: false,
        },
        {
            name: "page.html",
            problem: "Problem WEB_PAGE_NOT_ALLOWED",
            canTryAgain: false,
        },
    ]);
    expect(onEnd).toHaveBeenCalledExactlyOnceWith({ saved: 1, failed: 1 });
});

test("a problem of our server does not stop the next file", async () => {
    const { queue, running, settle } = openQueue();
    queue.add(chosen("a.txt", "b.txt"));

    running[0].fail(problem(500, "INTERNAL_SERVER_ERROR"));
    await settle();

    expect(namesOf(running)).toEqual(["a.txt", "b.txt"]);
    expect(queue.getState().failed).toMatchObject([{ canTryAgain: true }]);
});

test.each([
    [0, "NO_CONNECTION"],
    [401, "UNAUTHORIZED"],
    [403, "FILES_OFF"],
    [409, "STORAGE_FULL"],
    [429, "UPLOAD_LIMIT_REACHED"],
] as const)(
    "%d %s stops all files, and they can start again",
    async (status, code) => {
        const { queue, running, settle, onError, onEnd } = openQueue();
        queue.add(chosen("a.txt", "b.txt", "c.txt"));

        running[0].fail(problem(status, code));
        await settle();

        expect(running).toHaveLength(1);
        expect(queue.getState()).toMatchObject({
            current: null,
            waiting: [],
            failed: [
                { problem: `Problem ${code}`, canTryAgain: true },
                { problem: "Not uploaded yet.", canTryAgain: true },
                { problem: "Not uploaded yet.", canTryAgain: true },
            ],
        });
        expect(onError).toHaveBeenCalledExactlyOnceWith(problem(status, code));
        expect(onEnd).toHaveBeenCalledExactlyOnceWith({ saved: 0, failed: 3 });

        queue.tryAgain();

        expect(namesOf(running)).toEqual(["a.txt", "a.txt"]);
        expect(namesOf(queue.getState().waiting)).toEqual(["b.txt", "c.txt"]);
        expect(queue.getState().failed).toEqual([]);
    },
);

test("the user can cancel everything that is not sent yet", async () => {
    const { queue, running, settle, onError, onEnd } = openQueue();
    queue.add(chosen("a.txt", "b.txt"));

    queue.cancel();
    await settle();

    expect(running).toHaveLength(1);
    expect(running[0].signal.aborted).toBe(true);
    expect(queue.getState()).toMatchObject({
        current: null,
        waiting: [],
        failed: [],
    });
    expect(onError).not.toHaveBeenCalled();
    expect(onEnd).not.toHaveBeenCalled();
});

test("a file that is completely sent goes on after cancelling", async () => {
    const { queue, running, settle, onEnd } = openQueue();
    queue.add(chosen("a.txt", "b.txt"));
    running[0].onProgress(1);

    queue.cancel();
    expect(running[0].signal.aborted).toBe(false);

    running[0].save();
    await settle();

    expect(running).toHaveLength(1);
    expect(onEnd).toHaveBeenCalledExactlyOnceWith({ saved: 1, failed: 0 });
});

test("only wrong files start nothing, and the user can close the message", () => {
    const { queue, running, onEnd } = openQueue();

    queue.add([{ file: file("empty.txt"), problem: "This file is empty." }]);
    queue.tryAgain();

    expect(running).toHaveLength(0);
    expect(onEnd).not.toHaveBeenCalled();
    expect(queue.getState().failed).toHaveLength(1);

    queue.forgetFailed();
    expect(queue.getState().failed).toEqual([]);
});
