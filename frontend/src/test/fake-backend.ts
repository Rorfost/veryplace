import { vi } from "vitest";

type Answer = {
    status: number;
    /** The body of a normal answer, or the "code", "detail" and "errors" of an error. */
    body?: unknown;
    headers?: HeadersInit;
};

/**
 * Answers the requests of the page in place of the real backend, one answer after the other.
 * Returns the requests that the page sent.
 */
export function fakeBackend(...answers: Answer[]) {
    const requests: { path: string; body: unknown }[] = [];

    vi.stubGlobal(
        "fetch",
        vi.fn(async (address: string, options?: RequestInit) => {
            const answer = answers.shift();

            if (!answer) {
                throw new Error(`The test has no answer for ${address}`);
            }

            requests.push({
                path: address.replace("/api/v1", ""),
                body: options?.body ? JSON.parse(String(options.body)) : null,
            });

            return new Response(
                answer.body === undefined ? null : JSON.stringify(answer.body),
                { status: answer.status, headers: answer.headers },
            );
        }),
    );

    // The API client asks for this cookie before the first change.
    document.cookie = "XSRF-TOKEN=token; path=/";

    return requests;
}
