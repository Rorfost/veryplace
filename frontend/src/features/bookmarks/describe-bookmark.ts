import { withoutScheme } from "@/lib/short-address";
import type { Bookmark } from "./queries";

/** Everybody knows this part, so nobody needs to read it. */
const withoutWww = (address: string) => address.replace(/^www\./, "");

/**
 * What the list shows. Without a title, the address takes its place. "site" is the name of the
 * website, such as "bbc.com".
 */
export function describeBookmark({
    title,
    url,
}: Pick<Bookmark, "title" | "url">) {
    return {
        name: title ?? withoutWww(withoutScheme(url)),
        site: withoutWww(new URL(url).host),
    };
}
