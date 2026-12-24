import { useEffect, useState, useSyncExternalStore } from "react";

/**
 * Takes the code of a link in an email out of the address, such as "/confirm-email#token=...".
 * Then the code is not in the address bar, where others could see or copy it.
 *
 * It is undefined until React is ready, and null when there is no code.
 */
export function useLinkToken() {
    const inAddress = useSyncExternalStore(neverChanges, readToken, onServer);

    const [token, setToken] = useState(inAddress);

    // Keep the first answer, because the address is empty after the next step.
    if (token === undefined && inAddress !== undefined) {
        setToken(inAddress);
    }

    useEffect(() => {
        if (token) {
            window.history.replaceState(null, "", window.location.pathname);
        }

        window.addEventListener("hashchange", startAgain);

        return () => window.removeEventListener("hashchange", startAgain);
    }, [token]);

    return token;
}

function readToken() {
    const values = new URLSearchParams(window.location.hash.slice(1));

    return values.get("token") || null;
}

/** The browser never sends the part after "#", so the server cannot know it. */
function onServer() {
    return undefined;
}

function neverChanges() {
    return () => {};
}

/** The user opened another link in the same tab. Only the part after "#" is new, so no page loads. */
function startAgain() {
    if (readToken()) {
        window.location.reload();
    }
}
