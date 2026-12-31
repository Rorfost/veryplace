import type {
    ApiAnswer,
    ApiPath,
    BodyAndOptions,
    FieldError,
    OptionsWithQuery,
    Problem,
    UploadPath,
} from "./api-contract";
import { noteRequest } from "./request-log";

/** The codes of the backend, and two for when the backend did not answer. */
export type ApiErrorCode =
    Problem["code"] | "NO_CONNECTION" | "SERVER_UNAVAILABLE";

type ApiErrorDetails = {
    status: number;
    code: ApiErrorCode;
    fieldErrors?: FieldError[];
    errorId?: string;
    retryAfterSeconds?: number;
};

/** Every failed request ends with this error. Its message is written for the user. */
export class ApiError extends Error {
    /** The HTTP status, or 0 when there was no answer. */
    readonly status: number;

    /** A fixed name for the error. Check this and never the message, because the text can change. */
    readonly code: ApiErrorCode;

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

type Method = "GET" | "POST" | "PUT" | "PATCH" | "DELETE";

type RequestOptions = {
    /** Cancels the request. TanStack Query gives one to every "queryFn". */
    signal?: AbortSignal;
    /** Such as the key of something that was shared without an account. */
    headers?: Record<string, string>;
    /** For the last moment of a page: the browser sends the request also when the page is gone. */
    keepalive?: boolean;
};

/** An empty value is left out. */
type Query = Record<string, string | undefined>;

type SendOptions = RequestOptions & { query?: Query };

export type UploadOptions = {
    /** Cancels the upload. */
    signal: AbortSignal;
    /** Gets how much is sent, from 0 to 1. At 1, our server is still saving the file. */
    onProgress: (sent: number) => void;
};

type UploadExtras = {
    /** Such as the key of a visit. */
    headers: Record<string, string>;
    /** What the form has next to the file. */
    fields: Record<string, string>;
};

/**
 * Sends requests to our backend, from the browser only. The address has no website name, so the
 * browser sends the login cookie by itself. "next.config.ts" passes the request on to the backend.
 *
 * TypeScript knows every address, its fields and its answer from the API contract.
 */
export const api = {
    get: <Path extends ApiPath<"get">>(
        path: Path,
        ...[options]: OptionsWithQuery<"get", Path, RequestOptions>
    ) => send<ApiAnswer<"get", Path>>("GET", path, undefined, options),

    post: <Path extends ApiPath<"post">>(
        path: Path,
        ...[body, options]: BodyAndOptions<"post", Path, RequestOptions>
    ) => send<ApiAnswer<"post", Path>>("POST", path, body, options),

    put: <Path extends ApiPath<"put">>(
        path: Path,
        ...[body, options]: BodyAndOptions<"put", Path, RequestOptions>
    ) => send<ApiAnswer<"put", Path>>("PUT", path, body, options),

    patch: <Path extends ApiPath<"patch">>(
        path: Path,
        ...[body, options]: BodyAndOptions<"patch", Path, RequestOptions>
    ) => send<ApiAnswer<"patch", Path>>("PATCH", path, body, options),

    delete: <Path extends ApiPath<"delete">>(
        path: Path,
        options?: RequestOptions,
    ) => send<ApiAnswer<"delete", Path>>("DELETE", path, undefined, options),

    upload: <Path extends UploadPath>(
        path: Path,
        file: File,
        options?: Partial<UploadOptions & UploadExtras> & { query?: Query },
    ) =>
        sendFile<ApiAnswer<"post", Path>>(
            withQuery(path, options?.query),
            file,
            options,
        ),

    /** For a file that the page must change first. To only show a picture, use its address. */
    getFile: async (path: ApiPath<"get">) => {
        const response = await fetchFromApi(path, {});

        if (!response.ok) {
            throw await toApiError(response);
        }

        return response.blob();
    },
};

async function send<T>(
    method: Method,
    path: string,
    body?: unknown,
    options?: SendOptions,
): Promise<T> {
    const headers = new Headers({
        Accept: "application/json",
        ...options?.headers,
    });

    if (body !== undefined) {
        headers.set("Content-Type", "application/json");
    }

    if (method !== "GET") {
        headers.set("X-XSRF-TOKEN", await getCsrfToken());
    }

    const response = await fetchFromApi(withQuery(path, options?.query), {
        method,
        headers,
        body: body === undefined ? undefined : JSON.stringify(body),
        signal: options?.signal,
        keepalive: options?.keepalive,
    });

    return readAnswer<T>(response);
}

function withQuery(path: string, values: Query = {}) {
    const query = new URLSearchParams();

    for (const [name, value] of Object.entries(values)) {
        // Otherwise it would send the word "undefined".
        if (value !== undefined) {
            query.set(name, value);
        }
    }

    return query.size > 0 ? `${path}?${query}` : path;
}

async function fetchFromApi(path: string, options: RequestInit) {
    try {
        return await noteRequest(options.method ?? "GET", path, () =>
            fetch(`/api/v1${path}`, options),
        );
    } catch (error) {
        // The browser throws a TypeError when it gets no answer. Other errors are not about the
        // connection, for example when we cancelled the request.
        if (!(error instanceof TypeError)) {
            throw error;
        }

        throw noConnection();
    }
}

/** "fetch" cannot say how much of a file is sent, so only uploads use the older way. */
async function sendFile<T>(
    path: string,
    file: File,
    {
        signal,
        onProgress,
        headers,
        fields,
    }: Partial<UploadOptions & UploadExtras> = {},
): Promise<T> {
    const csrfToken = await getCsrfToken();

    signal?.throwIfAborted();

    const form = new FormData();
    form.append("file", file);
    Object.entries(fields ?? {}).forEach(([name, value]) =>
        form.append(name, value),
    );

    const upload = () =>
        new Promise<Response>((resolve, reject) => {
            const request = new XMLHttpRequest();

            request.upload.onprogress = ({ loaded, total }) =>
                onProgress?.(loaded / total);

            request.onload = () => resolve(toResponse(request));
            request.onerror = () => reject(noConnection());
            request.onabort = () => reject(signal?.reason);
            signal?.addEventListener("abort", () => request.abort());

            request.open("POST", `/api/v1${path}`);
            request.setRequestHeader("Accept", "application/json");
            request.setRequestHeader("X-XSRF-TOKEN", csrfToken);
            Object.entries(headers ?? {}).forEach(([name, value]) =>
                request.setRequestHeader(name, value),
            );
            request.send(form);
        });

    return readAnswer<T>(await noteRequest("POST", path, upload));
}

/** So an upload reads its answer in the same way as every other request. */
function toResponse(request: XMLHttpRequest) {
    const retryAfter = request.getResponseHeader("Retry-After");

    // An empty text is a body too, and an answer such as 204 must not have one.
    return new Response(request.responseText || null, {
        status: request.status,
        headers: retryAfter ? { "Retry-After": retryAfter } : {},
    });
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

async function readAnswer<T>(response: Response) {
    if (!response.ok) {
        throw await toApiError(response);
    }

    return (await readData(response)) as T;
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
    const message =
        problem.code === "TOO_MANY_REQUESTS" && retryAfter
            ? `Too many tries. Try again in ${toMinutes(Number(retryAfter))}.`
            : problem.detail;

    return new ApiError(message, {
        status: response.status,
        code: problem.code,
        fieldErrors: problem.errors,
        errorId: problem.errorId,
        retryAfterSeconds: retryAfter ? Number(retryAfter) : undefined,
    });
}

/** Rounds up, so the user never comes back too early. */
function toMinutes(seconds: number) {
    const minutes = Math.ceil(seconds / 60);

    return minutes === 1 ? "1 minute" : `${minutes} minutes`;
}

function noConnection() {
    return new ApiError(
        "We could not reach VeryPlace. Check your internet connection and try again.",
        { status: 0, code: "NO_CONNECTION" },
    );
}

/** The answer did not come from our backend, for example because it is starting again. */
function serverUnavailable(response: Response) {
    return new ApiError(
        "VeryPlace is not available right now. Try again in a few minutes.",
        { status: response.status, code: "SERVER_UNAVAILABLE" },
    );
}
