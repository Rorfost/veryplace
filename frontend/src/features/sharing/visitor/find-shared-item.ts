import type { NextRequest } from "next/server";
import type { ApiErrorCode } from "@/lib/api-client";
import type { ApiAnswer } from "@/lib/api-contract";
import { withIds } from "@/lib/api-path";
import { isInsidePage } from "@/lib/page-address";
import { readSharedLink, type SharedLink } from "../shared-link";

/** What a visitor needs to open the item, or why it does not open. */
export type FoundItem =
    ApiAnswer<"get", "/shared-items/{code}"> | { problem: ApiErrorCode };

/** The proxy tells the page in this header what it found. */
export const FOUND_ITEM_HEADER = "x-shared-item";

const LONGEST_WAIT_IN_MILLISECONDS = 5000;

/**
 * For the proxy. Asks the backend about a public link before the page starts. A simple link opens
 * with this question, so ask only once. Returns nothing when the page is not a shared link.
 */
export async function findSharedItem({
    headers,
    nextUrl,
}: NextRequest): Promise<FoundItem | undefined> {
    if (!isInsidePage(nextUrl.pathname, "/s")) {
        return undefined;
    }

    const link = readSharedLink(nextUrl.pathname);

    return link
        ? askBackend(link, headers.get("X-Forwarded-For"))
        : { problem: "SHARED_ITEM_NOT_FOUND" };
}

async function askBackend(
    link: SharedLink,
    visitorAddress: string | null,
): Promise<FoundItem> {
    const path =
        "code" in link
            ? withIds("/shared-items/{code}", link)
            : withIds("/shared-items/{username}/{name}", link);

    try {
        const response = await fetch(
            `${process.env.BACKEND_ADDRESS}/api/v1${path}`,
            {
                // Without it, all visitors would share the limit for wrong links.
                headers: visitorAddress
                    ? { "X-Forwarded-For": visitorAddress }
                    : {},
                cache: "no-store",
                signal: AbortSignal.timeout(LONGEST_WAIT_IN_MILLISECONDS),
            },
        );

        const answer = await response.json();

        if (response.ok) {
            return answer;
        }

        if (answer?.code) {
            return { problem: answer.code };
        }
    } catch {
        // No connection, no answer in time, or an answer that is not from our backend.
    }

    return { problem: "SERVER_UNAVAILABLE" };
}
