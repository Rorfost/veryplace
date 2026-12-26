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

/** A header cannot hold every letter, but a file can have a name such as "यात्रा.pdf". */
export function writeFoundItem(item: FoundItem) {
    return encodeURIComponent(JSON.stringify(item));
}

export function readFoundItem(header: string): FoundItem {
    return JSON.parse(decodeURIComponent(header));
}

const LONGEST_WAIT_IN_MILLISECONDS = 5000;

/**
 * For the proxy. Asks the backend about a public link before the page starts. A simple link opens
 * with this question, so ask only once. Returns nothing when the page is not a shared link.
 */
export async function findSharedItem(
    request: NextRequest,
): Promise<FoundItem | undefined> {
    const page = request.nextUrl.pathname;

    if (!isInsidePage(page, "/s")) {
        return undefined;
    }

    const link = readSharedLink(page);

    return link
        ? askBackend(link, aboutVisitor(request))
        : { problem: "SHARED_ITEM_NOT_FOUND" };
}

/** What the backend needs to know about the visitor. It does not need the cookies. */
function aboutVisitor({ headers, method }: NextRequest) {
    const passedOn = new Headers();

    // The address is for the limit for wrong links. The others are for the numbers of the owner.
    for (const name of ["X-Forwarded-For", "User-Agent", "Referer"]) {
        const value = headers.get(name);

        if (value) {
            passedOn.set(name, value);
        }
    }

    if (method === "HEAD") {
        // A program that only checks the link. The backend counts only browsers.
        passedOn.set("User-Agent", "HEAD");
    }

    return passedOn;
}

async function askBackend(
    link: SharedLink,
    visitor: Headers,
): Promise<FoundItem> {
    const path =
        "code" in link
            ? withIds("/shared-items/{code}", link)
            : withIds("/shared-items/{username}/{name}", link);

    try {
        const response = await fetch(
            `${process.env.BACKEND_ADDRESS}/api/v1${path}`,
            {
                headers: visitor,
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
