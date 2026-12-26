import { cacheLife } from "next/cache";
import { connection } from "next/server";
import type { ApiAnswer } from "@/lib/api-contract";

const LONGEST_WAIT_IN_MILLISECONDS = 1000;

/**
 * For the server. We can turn sharing without an account off in the settings of the backend. Without
 * an answer it is off, so nobody fills in a form that cannot work.
 */
export async function isGuestSharingOn() {
    // Only for a real visit. An answer from the moment of the build would stay in the build.
    await connection();

    try {
        return await askBackend();
    } catch {
        return false;
    }
}

/** Every visitor of the home page needs the answer, so we ask only once a minute. */
async function askBackend() {
    "use cache";
    cacheLife("minutes");

    const response = await fetch(
        `${process.env.BACKEND_ADDRESS}/api/v1/guest-sharing`,
        {
            // Next.js would save it a second time, in a file that also survives a restart.
            cache: "no-store",
            signal: AbortSignal.timeout(LONGEST_WAIT_IN_MILLISECONDS),
        },
    );

    if (!response.ok) {
        // An error is never saved, so the next visitor asks again.
        throw new Error(`The backend answered ${response.status}`);
    }

    const { enabled }: ApiAnswer<"get", "/guest-sharing"> =
        await response.json();

    return enabled;
}
