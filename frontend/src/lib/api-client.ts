/** One wrong field. The field is missing when the error is about the whole request. */
export type FieldError = {
    field?: string;
    message: string;
};

type ApiErrorDetails = {
    status: number;
    code: string;
    fieldErrors?: FieldError[];
    errorId?: string;
    retryAfterSeconds?: number;
};

/** Every failed request ends with this error. Its message is written for the user. */
export class ApiError extends Error {
    /** The HTTP status, or 0 when there was no answer. */
    readonly status: number;

    /** A fixed name for the error. Check this and never the message, because the text can change. */
    readonly code: string;

    readonly fieldErrors: FieldError[];

    /** Only for mistakes on our side. The backend log has the same ID. */
    readonly errorId?: string;

    /** How long the user must wait after too many tries. */
    readonly retryAfterSeconds?: number;

    constructor(message: string, details: ApiErrorDetails) {
        super(message);

        this.name = "ApiError";
        this.status = details.status;
        this.code = details.code;
        this.fieldErrors = details.fieldErrors ?? [];
        this.errorId = details.errorId;
        this.retryAfterSeconds = details.retryAfterSeconds;
    }
}

type Method = "GET" | "POST" | "PATCH" | "DELETE";

type RequestOptions = {
    /** Cancels the request. TanStack Query gives one to every "queryFn". */
    signal?: AbortSignal;
};

/**
 * Sends requests to our backend, from the browser only. The address has no website name, so the
 * browser sends the login cookie by itself. "next.config.ts" passes the request on to the backend.
 */
export const api = {
    get: <T>(path: string, options?: RequestOptions) =>
        send<T>("GET", path, undefined, options),

    post: <T = void>(path: string, body?: unknown, options?: RequestOptions) =>
        send<T>("POST", path, body, options),

    patch: <T = void>(path: string, body?: unknown, options?: RequestOptions) =>
        send<T>("PATCH", path, body, options),

    delete: <T = void>(path: string, options?: RequestOptions) =>
        send<T>("DELETE", path, undefined, options),
};

async function send<T>(
    method: Method,
    path: string,
    body?: unknown,
    options?: RequestOptions,
): Promise<T> {
    const headers = new Headers({ Accept: "application/json" });

    if (body !== undefined) {
        headers.set("Content-Type", "application/json");
    }

    if (method !== "GET") {
        headers.set("X-XSRF-TOKEN", await getCsrfToken());
    }

    const response = await fetchFromApi(path, {
        method,
        headers,
        body: body === undefined ? undefined : JSON.stringify(body),
        signal: options?.signal,
    });

    if (!response.ok) {
        throw await toApiError(response);
    }

    return (await readData(response)) as T;
}

async function fetchFromApi(path: string, options: RequestInit) {
    try {
        return await fetch(`/api/v1${path}`, options);
    } catch (error) {
        // The browser throws a TypeError when it gets no answer. Other errors are not about the
        // connection, for example when we cancelled the request.
        if (!(error instanceof TypeError)) {
            throw error;
        }

        throw new ApiError(
            "We could not reach VeryPlace. Check your internet connection and try again.",
            { status: 0, code: "NO_CONNECTION" },
        );
    }
}

/* ---- CSRF ---- */

let runningTokenRequest: Promise<unknown> | undefined;

/**
 * Only our own pages can read this cookie. When a change sends its value back in a header, the
 * backend knows that the request does not come from another website.
 */
async function getCsrfToken() {
    if (!readCsrfCookie()) {
        // Two changes at the same time must share one request. Otherwise the second answer
        // replaces the token that the first change is about to use.
        runningTokenRequest ??= api.get("/csrf-token").finally(() => {
            runningTokenRequest = undefined;
        });

        await runningTokenRequest;
    }

    return readCsrfCookie();
}

function readCsrfCookie() {
    const name = "XSRF-TOKEN=";
    const cookie = document.cookie
        .split("; ")
        .find((item) => item.startsWith(name));

    return cookie?.slice(name.length) ?? "";
}

/* ---- Answers ---- */

/** The error format of the backend. See "Errors" in docs/CODE_RULES.md. */
type Problem = {
    detail: string;
    code: string;
    errors?: FieldError[];
    errorId?: string;
};

function isProblem(value: unknown): value is Problem {
    return (
        typeof value === "object" &&
        value !== null &&
        "detail" in value &&
        typeof value.detail === "string" &&
        "code" in value &&
        typeof value.code === "string"
    );
}

async function readData(response: Response): Promise<unknown> {
    const text = await response.text();

    // Many answers are empty, for example after we delete something.
    if (text === "") {
        return undefined;
    }

    try {
        return JSON.parse(text);
    } catch {
        throw serverUnavailable(response);
    }
}

async function toApiError(response: Response) {
    const problem = await readData(response);

    if (!isProblem(problem)) {
        return serverUnavailable(response);
    }

    const retryAfter = response.headers.get("Retry-After");

    return new ApiError(problem.detail, {
        status: response.status,
        code: problem.code,
        fieldErrors: problem.errors,
        errorId: problem.errorId,
        retryAfterSeconds: retryAfter ? Number(retryAfter) : undefined,
    });
}

/** The answer did not come from our backend, for example because it is starting again. */
function serverUnavailable(response: Response) {
    return new ApiError(
        "VeryPlace is not available right now. Try again in a few minutes.",
        { status: response.status, code: "SERVER_UNAVAILABLE" },
    );
}
