import { vi } from "vitest";
import { answerWithoutAccess } from "./no-access";

type Answer = "no connection" | "no answer yet" | NormalAnswer;

type NormalAnswer = {
    status: number;
    /** The body of a normal answer, or the "code", "detail" and "errors" of an error. */
    body?: unknown;
    headers?: HeadersInit;
};

/**
 * Answers the requests of the page in place of the real backend, one answer after the other.
 * Many pages ask for the collections of a thing and who has access. That has its own answer: there are none.
 * Returns the requests that the page sent.
 */
export function fakeBackend(...answers: Answer[]) {
    const requests: { path: string; body: unknown }[] = [];

    vi.stubGlobal(
        "fetch",
        vi.fn(async (address: string, options?: RequestInit) => {
            if (/\/(collections|collection-places)\b/.test(address)) {
                return Response.json({ items: [] });
            }

            const path = address.replace("/api/v1", "");
            const withoutAccess = answerWithoutAccess(path);

            if (withoutAccess) {
                return withoutAccess;
            }

            const answer = answers.shift();

            if (!answer) {
                throw new Error(`The test has no answer for ${address}`);
            }

            requests.push({
                path,
                body: options?.body ? JSON.parse(String(options.body)) : null,
            });

            if (answer === "no connection") {
                throw new TypeError("Failed to fetch");
            }

            if (answer === "no answer yet") {
                return new Promise<Response>(() => {});
            }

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
