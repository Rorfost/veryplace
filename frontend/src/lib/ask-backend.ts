/** Only our website and the backend know the secret. The same name is in "vercel.json". */
export const SECRET_HEADER = "X-Frontend-Secret";

/**
 * For the server. The browser uses "api" instead, because it talks only to our website.
 *
 * @param path starts with a slash, such as "/accounts/me"
 */
export function askBackend(
    path: string,
    { longestWait, headers }: { longestWait: number; headers?: HeadersInit },
) {
    const secret = process.env.FRONTEND_SECRET;
    const allHeaders = new Headers(headers);

    if (secret) {
        allHeaders.set(SECRET_HEADER, secret);
    }

    return fetch(`${process.env.BACKEND_ADDRESS}/api/v1${path}`, {
        headers: allHeaders,
        // Next.js must never save an answer by itself, because it can belong to one user.
        cache: "no-store",
        signal: AbortSignal.timeout(longestWait),
    });
}
