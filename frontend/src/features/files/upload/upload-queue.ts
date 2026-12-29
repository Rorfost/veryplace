import type { ApiError, ApiErrorCode, UploadOptions } from "@/lib/api-client";

/** A file that the user chose. */
export type ChosenFile = {
    file: File;
    /** Why we do not even try to upload it. */
    problem?: string;
};

export type FailedUpload = {
    file: File;
    problem: string;
    /** False when the same file can never work. */
    canTryAgain: boolean;
};

export type UploadState = {
    /** The file on its way. At 100 percent, our server is still saving it. */
    current: { file: File; percent: number } | null;
    waiting: File[];
    /** How many files are done since the queue was empty, for "Uploading 2 of 5 files". */
    finished: number;
    failed: FailedUpload[];
};

type UploadQueueOptions = {
    send: (
        file: File,
        options: UploadOptions,
        collectionId?: string,
    ) => Promise<unknown>;
    onSaved: () => void;
    onError: (error: ApiError) => void;
    /** When no file waits anymore. It does not count files that the user cancelled. */
    onEnd: (result: { saved: number; failed: number }) => void;
};

/** These errors are about the file itself. Every other one can go away. */
const WRONG_FILE: ApiErrorCode[] = [
    "FILE_EMPTY",
    "FILE_TOO_LARGE",
    "WEB_PAGE_NOT_ALLOWED",
    "HARMFUL_FILE",
];

const NOTHING: UploadState = {
    current: null,
    waiting: [],
    finished: 0,
    failed: [],
};

export type UploadQueue = ReturnType<typeof createUploadQueue>;

/**
 * Uploads files one after the other. It is not a part of a page, so an upload goes on while the
 * user looks at something else in VeryPlace.
 */
export function createUploadQueue({
    send,
    onSaved,
    onError,
    onEnd,
}: UploadQueueOptions) {
    let state = NOTHING;
    let cancelCurrent = () => {};
    /** Where a file goes. It stays there for a second try too. */
    const collectionOf = new WeakMap<File, string>();
    const listeners = new Set<() => void>();

    function change(changes: Partial<UploadState>) {
        state = { ...state, ...changes };
        listeners.forEach((listener) => listener());
    }

    async function sendAll() {
        const result = { saved: 0, failed: 0 };

        while (state.waiting.length > 0) {
            const [file, ...waiting] = state.waiting;
            change({ current: { file, percent: 0 }, waiting });

            const outcome = await sendOne(file);

            if (outcome === "cancelled") {
                continue;
            }

            if (outcome === "saved") {
                result.saved++;
                change({ finished: state.finished + 1 });
                onSaved();
                continue;
            }

            const failed = toFailed(file, outcome);
            // Without space or a connection, the next files would fail in the same way.
            const rest = stopsTheRest(outcome) ? state.waiting : [];

            result.failed += 1 + rest.length;
            change({
                finished: state.finished + 1,
                waiting: rest.length > 0 ? [] : state.waiting,
                failed: [
                    ...state.failed,
                    failed,
                    ...rest.map((other) => ({
                        file: other,
                        problem: "Not uploaded yet.",
                        canTryAgain: true,
                    })),
                ],
            });
            onError(outcome);
        }

        change({ current: null, finished: 0 });

        if (result.saved + result.failed > 0) {
            onEnd(result);
        }
    }

    async function sendOne(file: File) {
        const controller = new AbortController();
        cancelCurrent = () => controller.abort();

        try {
            await send(
                file,
                {
                    signal: controller.signal,
                    onProgress: (sent) =>
                        change({ current: { file, percent: sent * 100 } }),
                },
                collectionOf.get(file),
            );

            return "saved";
        } catch (error) {
            return controller.signal.aborted
                ? "cancelled"
                : (error as ApiError);
        }
    }

    function addWaiting(files: File[], failed: FailedUpload[]) {
        const isIdle = state.current === null;

        change({ waiting: [...state.waiting, ...files], failed });

        if (isIdle) {
            void sendAll();
        }
    }

    return {
        getState: () => state,

        subscribe(listener: () => void) {
            listeners.add(listener);

            return () => void listeners.delete(listener);
        },

        /** @param collectionId puts the files into this collection too */
        add(chosen: ChosenFile[], collectionId?: string) {
            if (collectionId) {
                chosen.forEach(({ file }) =>
                    collectionOf.set(file, collectionId),
                );
            }

            const refused = chosen.flatMap(({ file, problem }) =>
                problem ? [{ file, problem, canTryAgain: false }] : [],
            );

            addWaiting(
                chosen
                    .filter(({ problem }) => !problem)
                    .map(({ file }) => file),
                [...state.failed, ...refused],
            );
        },

        /** A file that is completely sent stays, because our server is already saving it. */
        cancel() {
            change({ waiting: [] });

            if (state.current && state.current.percent < 100) {
                cancelCurrent();
            }
        },

        tryAgain() {
            addWaiting(
                state.failed
                    .filter(({ canTryAgain }) => canTryAgain)
                    .map(({ file }) => file),
                state.failed.filter(({ canTryAgain }) => !canTryAgain),
            );
        },

        forgetFailed: () => change({ failed: [] }),
    };
}

function toFailed(file: File, { code, message }: ApiError): FailedUpload {
    return {
        file,
        problem: message,
        canTryAgain: !WRONG_FILE.includes(code),
    };
}

/** True for an error that is about the user or the whole app, and not about one file. */
function stopsTheRest({ status, code }: ApiError) {
    return status < 500 && !WRONG_FILE.includes(code);
}
