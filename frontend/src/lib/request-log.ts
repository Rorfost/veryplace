/** A request to our backend that is over. */
export type FinishedRequest = {
    method: string;
    /** Without "/api/v1". */
    path: string;
    /** Empty when the server did not answer. */
    status: number | null;
    milliseconds: number;
};

type Watcher = (request: FinishedRequest) => void;

let watcher: Watcher | undefined;

/** Enough for a page. X-ray may never come, for example after a login with another account. */
const MOST_WAITING = 50;

/** What finished before somebody watches. Empty when nobody will. */
let waiting: FinishedRequest[] | undefined;

/** X-ray loads a moment after the page, so the first requests of the page have to wait for it. */
export function keepRequestsForWatcher() {
    waiting ??= [];
}

/** Only for X-ray in developer mode. Without it, nobody watches and nothing is saved. */
export function watchRequests(newWatcher: Watcher) {
    watcher = newWatcher;
    waiting?.forEach(newWatcher);
    waiting = undefined;

    return () => {
        watcher = undefined;
    };
}

/** Runs a request, and tells X-ray about it. */
export async function noteRequest(
    method: string,
    path: string,
    request: () => Promise<Response>,
) {
    const startedAt = performance.now();
    const note = (status: number | null) => {
        const finished = {
            method,
            path,
            status,
            milliseconds: Math.round(performance.now() - startedAt),
        };

        if (waiting && waiting.length < MOST_WAITING) {
            waiting.push(finished);
        }

        watcher?.(finished);
    };

    try {
        const response = await request();
        note(response.status);

        return response;
    } catch (error) {
        note(null);

        throw error;
    }
}
