import type { Metadata } from "next";
import { headers } from "next/headers";
import { FreshVisit } from "@/components/fresh-visit";
import { MessagePage } from "@/components/message";
import { readSharedLink } from "@/features/sharing/shared-link";
import {
    FOUND_ITEM_HEADER,
    readFoundItem,
    type FoundItem,
} from "@/features/sharing/visitor/find-shared-item";
import { SharedItemScreen } from "@/features/sharing/visitor/shared-item-screen";

export const metadata: Metadata = {
    // Says nothing about the item, because chat apps show it in a preview.
    title: "Shared link",
    description: "Someone shared this with VeryPlace.",
    robots: { index: false },
};

/**
 * The page may wait. Visitors come from other websites, and the answer is ready before it starts.
 */
export const instant = false;

/**
 * Everything that people share. "proxy.ts" already asked the backend. It sent the visitor to the
 * website of a simple link, so only the other links come here.
 */
export default async function SharedItemPage({
    params,
}: PageProps<"/s/[...path]">) {
    const { path } = await params;
    const link = readSharedLink(`/s/${path.join("/")}`);
    const found = (await headers()).get(FOUND_ITEM_HEADER);

    const item: FoundItem = found
        ? readFoundItem(found)
        : { problem: "SERVER_UNAVAILABLE" };

    return (
        <FreshVisit>
            <MessagePage>
                {link && <SharedItemScreen link={link} item={item} />}
            </MessagePage>
        </FreshVisit>
    );
}
