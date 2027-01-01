"use client";

import Link from "next/link";
import { addressOf, itemIcons, toItemKind } from "@/components/item-kinds";
import { ListRow } from "@/components/list-row";
import { LoadingProblem } from "@/components/loading-problem";
import { showProblem } from "@/components/show-problem";
import { Button } from "@/components/ui/button";
import { LoadingIndicator } from "@/components/ui/spinner";
import { NoItemsYet } from "@/features/sharing/owner/no-items-yet";
import { countOf } from "@/lib/count-of";
import { useCloseForOthers } from "../mutations";
import { describeOthers } from "../people/describe-others";
import { type OpenThing, type SharedByMe, useSharedByMe } from "../queries";
import { SharedHeading } from "./shared-heading";

/** Everything of the user that other people can open, on one page. Each of them closes with one click. */
export function SharedByMeScreen() {
    const shared = useSharedByMe();

    return (
        <div className="@container max-w-4xl">
            <SharedHeading />

            {shared.isPending && (
                <LoadingIndicator>Loading what you share…</LoadingIndicator>
            )}

            {shared.isLoadingError && (
                <LoadingProblem
                    title="We could not load what you share"
                    message={shared.error.message}
                    loading={shared.isFetching}
                    onTryAgain={() => shared.refetch()}
                />
            )}

            {shared.data && <OpenThings shared={shared.data} />}
        </div>
    );
}

function OpenThings({ shared }: { shared: SharedByMe }) {
    const { items } = shared;

    return (
        <>
            {items.length === 0 ? (
                <NoItemsYet text="No collection, note or file of yours is open for others. Use “Share” on one of them to add people or to make a link." />
            ) : (
                <>
                    <p className="max-w-prose text-pretty text-muted-foreground">
                        Other people can open these things. “Close” ends it for
                        everybody at once, and you can open it again later.
                    </p>
                    <ul className="mt-2">
                        {items.map((item) => (
                            <OpenThingRow
                                key={item.itemId}
                                item={item as OpenThing}
                            />
                        ))}
                    </ul>
                </>
            )}

            <LinksAndTexts {...shared} />
        </>
    );
}

function OpenThingRow({ item }: { item: OpenThing }) {
    const { itemId, people, hasLink, canVisitorsEdit, isClosed, links } = item;
    const close = useCloseForOthers();
    const kind = toItemKind(item.kind);
    const name = item.name || `Empty ${kind}`;

    return (
        <ListRow
            icon={itemIcons[kind]}
            isQuiet={isClosed}
            href={addressOf(kind, itemId)}
            name={name}
            action={
                <Button
                    variant="outline"
                    size="sm"
                    aria-label={`${isClosed ? "Open again" : "Close"}: ${name}`}
                    loading={close.isPending}
                    onClick={() =>
                        close.mutate(
                            { kind: item.kind, itemId, isClosed: !isClosed },
                            { onError: showProblem },
                        )
                    }
                    className="mt-1 mr-2"
                >
                    {isClosed ? "Open again" : "Close"}
                </Button>
            }
        >
            <span className="first-letter:uppercase">
                {isClosed
                    ? "Closed for others"
                    : describeOthers(people, hasLink)}
            </span>
            {hasLink && canVisitorsEdit && !isClosed && (
                <span>With the link, people can edit it</span>
            )}
            {links > 1 && !isClosed && <span>{countOf(links, "link")}</span>}
            {item.collects && !isClosed && <span>People can add things</span>}
        </ListRow>
    );
}

/** They have their own pages, so here is only how many there are. */
function LinksAndTexts({
    openLinks,
    openTexts,
}: Pick<SharedByMe, "openLinks" | "openTexts">) {
    const lines = [
        {
            count: openLinks,
            thing: "short link",
            href: "/links",
            page: "Links",
        },
        { count: openTexts, thing: "text", href: "/texts", page: "Texts" },
    ].filter(({ count }) => count > 0);

    if (lines.length === 0) {
        return null;
    }

    return (
        <section className="mt-8 border-t pt-5">
            <h2 className="font-semibold">Links and texts</h2>
            <ul className="mt-1 text-muted-foreground">
                {lines.map(({ count, thing, href, page }) => (
                    <li key={href}>
                        {countOf(count, thing)} {count === 1 ? "is" : "are"}{" "}
                        open for everybody who has the address. See{" "}
                        <Link
                            href={href}
                            className="inline-block min-h-8 content-center rounded-sm text-link underline underline-offset-4 focus-visible:outline-2 focus-visible:outline-ring"
                        >
                            {page}
                        </Link>
                        .
                    </li>
                ))}
            </ul>
        </section>
    );
}
